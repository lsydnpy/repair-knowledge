package com.repair.modules.chat.controller;

import com.repair.common.BusinessException;
import com.repair.common.Result;
import com.repair.modules.chat.dto.ChatMessageVO;
import com.repair.modules.chat.dto.ChatSessionVO;
import com.repair.modules.chat.entity.ChatSession;
import com.repair.modules.chat.service.ChatService;
import com.repair.modules.system.service.SystemService;
import com.repair.common.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI对话 Controller
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "AI智能问答", description = "AI对话、会话管理")
public class ChatController {

    private final ChatService chatService;
    private final SystemService systemService;

    @Operation(summary = "创建对话会话")
    @PostMapping("/api/chat/session")
    public Result<ChatSession> createSession(@RequestBody Map<String, String> body) {
        return Result.success(chatService.createSession(
                body.get("title"), body.get("modelId")));
    }

    @Operation(summary = "获取会话列表")
    @GetMapping("/api/chat/session/list")
    public Result<PageResult<ChatSessionVO>> listSessions(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(chatService.listSessions(page, size));
    }

    @Operation(summary = "发送消息（SSE流式响应）", description = "基于DeepSeek的AI流式对话")
    @PostMapping(value = "/api/chat/message", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendMessage(@RequestBody Map<String, Object> body) {
        String content = getString(body, "content");
        if (content == null) content = getString(body, "message");
        if (content == null) content = getString(body, "prompt");
        if (content == null || content.isBlank()) {
            throw new BusinessException(400, "消息内容不能为空");
        }

        // sessionId 为空时自动创建新会话
        Long sessionId = getLong(body, "sessionId");
        if (sessionId == null) {
            ChatSession session = chatService.createSession(
                    content.length() > 30 ? content.substring(0, 30) : content, null);
            sessionId = session.getId();
        }

        return chatService.sendMessage(sessionId, content);
    }

    private String getString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : null;
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        try {
            return Long.valueOf(val.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 会话历史消息 */
    @GetMapping("/api/chat/session/{id}/messages")
    public Result<List<ChatMessageVO>> getMessages(@PathVariable Long id) {
        return Result.success(chatService.getMessages(id));
    }

    /** 删除会话 */
    @DeleteMapping("/api/chat/session/{id}")
    public Result<Void> deleteSession(@PathVariable Long id) {
        chatService.deleteSession(id);
        return Result.success();
    }

}
