package com.repair.modules.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.ai.PromptTemplates;
import com.repair.ai.RagService;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.chat.dto.ChatMessageVO;
import com.repair.modules.chat.dto.ChatSessionVO;
import com.repair.modules.chat.entity.ChatMessage;
import com.repair.modules.chat.entity.ChatSession;
import com.repair.modules.chat.mapper.ChatMessageMapper;
import com.repair.modules.chat.mapper.ChatSessionMapper;
import com.repair.modules.system.entity.ModelConfig;
import com.repair.modules.system.mapper.ModelConfigMapper;
import com.repair.security.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * AI对话服务
 * <p>
 * SSE 流式输出当前使用模拟返回，接入 LangChain4j 后替换为真实大模型调用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final RagService ragService;
    private final ChatClient.Builder chatClientBuilder;
    private final ObjectMapper objectMapper;
    private final ModelConfigMapper modelConfigMapper;

    /** 创建会话 */
    @Transactional
    public ChatSession createSession(String title, String modelId) {
        ChatSession session = new ChatSession();
        session.setSessionNo("S" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString().substring(0, 4));
        session.setUserId(SecurityUtils.getCurrentUserId());
        session.setTitle(title != null ? title : "新对话");
        session.setModelId(modelId);
        session.setMessageCount(0);
        chatSessionMapper.insert(session);
        return session;
    }

    /** 会话列表 */
    public PageResult<ChatSessionVO> listSessions(long page, long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<ChatSession> pageResult = chatSessionMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<ChatSession>()
                        .eq(ChatSession::getUserId, userId)
                        .orderByDesc(ChatSession::getUpdateTime)
        );

        // 批量查询每个会话的最后一条消息
        List<Long> sessionIds = pageResult.getRecords().stream()
                .map(ChatSession::getId).collect(Collectors.toList());
        Map<Long, String> lastMsgMap = new HashMap<>();
        if (!sessionIds.isEmpty()) {
            List<ChatMessage> lastMsgs = chatMessageMapper.selectList(
                    new LambdaQueryWrapper<ChatMessage>()
                            .in(ChatMessage::getSessionId, sessionIds)
                            .orderByDesc(ChatMessage::getCreateTime)
            );
            // 手动取每组第一条（按 sessionId 分组去重）
            for (ChatMessage msg : lastMsgs) {
                lastMsgMap.putIfAbsent(msg.getSessionId(), msg.getContent());
            }
        }

        List<ChatSessionVO> vos = pageResult.getRecords().stream().map(s -> {
            ChatSessionVO vo = new ChatSessionVO();
            vo.setId(s.getId());
            vo.setSessionNo(s.getSessionNo());
            vo.setTitle(s.getTitle());
            vo.setModelId(s.getModelId());
            vo.setMessageCount(s.getMessageCount());
            vo.setCreateTime(s.getCreateTime() != null ? s.getCreateTime().toString() : null);
            vo.setUpdateTime(s.getUpdateTime() != null ? s.getUpdateTime().toString() : null);
            vo.setLastMessage(lastMsgMap.get(s.getId()));
            return vo;
        }).collect(Collectors.toList());
        return PageResult.of(vos, pageResult.getTotal(), page, size);
    }

    /** 获取会话历史消息 */
    public List<ChatMessageVO> getMessages(Long sessionId) {
        List<ChatMessage> messages = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionId, sessionId)
                        .orderByAsc(ChatMessage::getCreateTime)
        );
        List<ChatMessageVO> vos = new ArrayList<>();
        for (ChatMessage msg : messages) {
            ChatMessageVO vo = new ChatMessageVO();
            vo.setId(msg.getId());
            vo.setRole(msg.getRole());
            vo.setRoleName(getRoleName(msg.getRole()));
            vo.setContent(msg.getContent());
            vo.setReferences(new ArrayList<>()); // 引用暂未持久化，返回空数组
            vo.setTokenCount(msg.getTokenCount());
            vo.setCreateTime(msg.getCreateTime() != null ? msg.getCreateTime().toString() : null);
            vos.add(vo);
        }
        return vos;
    }

    private String getRoleName(Integer role) {
        if (role == null) return null;
        return role == 0 ? "用户" : role == 1 ? "助手" : "系统";
    }

    /** 删除会话（逻辑删除） */
    @Transactional
    public void deleteSession(Long sessionId) {
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }
        session.setDeleted(1);
        chatSessionMapper.updateById(session);

        // 级联逻辑删除消息
        ChatMessage msgUpdate = new ChatMessage();
        msgUpdate.setDeleted(1);
        chatMessageMapper.update(msgUpdate,
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getSessionId, sessionId));
    }

    /**
     * 从 model_config 表动态构建 ChatClient
     * 查询默认启用的对话模型，如果找不到则回退到 application.yml 配置
     */
    private ChatClient buildChatClient() {
        ModelConfig config = modelConfigMapper.selectOne(
            new LambdaQueryWrapper<ModelConfig>()
                .eq(ModelConfig::getType, "chat")
                .eq(ModelConfig::getDefaultFlag, 1)
                .eq(ModelConfig::getEnabledFlag, 1)
                .last("LIMIT 1")
        );
        if (config != null && StringUtils.hasText(config.getApiEndpoint())
                && StringUtils.hasText(config.getApiKey())) {
            OpenAiApi api = new OpenAiApi(config.getApiEndpoint(), config.getApiKey());
            OpenAiChatOptions options = OpenAiChatOptions.builder()
                .withModel(config.getModelIdentifier())
                .build();
            OpenAiChatModel chatModel = new OpenAiChatModel(api, options);
            return ChatClient.create(chatModel);
        }
        // 回退：使用 application.yml 中的默认配置
        return chatClientBuilder.build();
    }

    /** SSE 流式发送消息 */
    public SseEmitter sendMessage(Long sessionId, String content) {
        Long userId = SecurityUtils.getCurrentUserId();
        ChatSession session = chatSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BusinessException(404, "会话不存在");
        }

        // 保存用户消息
        ChatMessage userMsg = new ChatMessage();
        userMsg.setSessionId(sessionId);
        userMsg.setRole(0);
        userMsg.setContent(content);
        userMsg.setMessageType(0);
        chatMessageMapper.insert(userMsg);

        // RAG 检索相关知识
        String context = ragService.retrieveContext(content, 5);

        // SSE 流式返回
        SseEmitter emitter = new SseEmitter(120_000L);
        Long messageId = userMsg.getId();

        try {
            emitter.send(SseEmitter.event().name("start")
                    .data(objectMapper.writeValueAsString(new SseStartEvent("start", messageId))));
        } catch (IOException e) {
            log.error("Failed to send start event", e);
            emitter.completeWithError(e);
            return emitter;
        }

        ChatClient chatClient = buildChatClient();
        String prompt = PromptTemplates.SYSTEM_PROMPT.replace("{context}", context);

        org.springframework.security.core.context.SecurityContext securityContext = org.springframework.security.core.context.SecurityContextHolder.getContext();

        Flux<String> flux = chatClient.prompt()
                .system(prompt)
                .user(content)
                .stream()
                .content();

        StringBuilder fullResponse = new StringBuilder();

        flux.subscribe(
            chunk -> {
                org.springframework.security.core.context.SecurityContextHolder.setContext(securityContext);
                try {
                    fullResponse.append(chunk);
                    emitter.send(SseEmitter.event().name("delta")
                            .data(objectMapper.writeValueAsString(new SseDeltaEvent("delta", chunk))));
                } catch (Exception e) {
                    log.error("Failed to send SSE chunk", e);
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            },
            error -> {
                org.springframework.security.core.context.SecurityContextHolder.setContext(securityContext);
                try {
                    log.error("SSE 流式输出异常", error);
                    try {
                        emitter.send(SseEmitter.event().name("error")
                                .data(objectMapper.writeValueAsString(new SseErrorEvent("error", "AI服务暂时不可用"))));
                    } catch (IOException ignored) {}
                    emitter.completeWithError(error);
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            },
            () -> {
                org.springframework.security.core.context.SecurityContextHolder.setContext(securityContext);
                try {
                    String finalResponse = fullResponse.toString();
                    
                    // 保存助手消息
                    ChatMessage assistantMsg = new ChatMessage();
                    assistantMsg.setSessionId(sessionId);
                    assistantMsg.setRole(1);
                    assistantMsg.setContent(finalResponse);
                    assistantMsg.setMessageType(0);
                    assistantMsg.setTokenCount(finalResponse.length());
                    chatMessageMapper.insert(assistantMsg);

                    // 更新会话消息数
                    session.setMessageCount(session.getMessageCount() + 2);
                    chatSessionMapper.updateById(session);

                    emitter.send(SseEmitter.event().name("end")
                            .data(objectMapper.writeValueAsString(new SseEndEvent("end",
                                    assistantMsg.getId(), assistantMsg.getTokenCount(), finalResponse))));
                    emitter.complete();
                } catch (Exception e) {
                    log.error("Error in onComplete", e);
                    emitter.completeWithError(e);
                } finally {
                    org.springframework.security.core.context.SecurityContextHolder.clearContext();
                }
            }
        );

        return emitter;
    }

    private record SseStartEvent(String type, long messageId) {}
    private record SseDeltaEvent(String type, String content) {}
    private record SseErrorEvent(String type, String message) {}
    private record SseEndEvent(String type, long messageId, int tokenCount, String fullContent) {}
}