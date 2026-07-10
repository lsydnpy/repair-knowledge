package com.repair.modules.knowledge.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.DocTypeEnum;
import com.repair.common.PageResult;
import com.repair.common.TextUtils;
import com.repair.modules.knowledge.dto.SearchHistoryVO;
import com.repair.modules.knowledge.dto.SearchRequest;
import com.repair.modules.knowledge.dto.SearchResultItem;
import com.repair.modules.knowledge.entity.KnowledgeDocument;
import com.repair.modules.knowledge.entity.SearchHistory;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import com.repair.modules.knowledge.mapper.SearchHistoryMapper;
import com.repair.modules.knowledge.service.KnowledgeService;
import com.repair.modules.user.entity.SysUser;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.FileSystemResource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 知识检索服务实现
 * <p>
 * 语义检索暂用 MySQL FULLTEXT 全文索引兜底，后续接入向量数据库后替换。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final SearchHistoryMapper searchHistoryMapper;
    private final SysUserMapper sysUserMapper;

    @Override
    public List<SearchResultItem> semanticSearch(SearchRequest request) {
        String query = request.getQuery();
        Integer topK = request.getTopK() != null ? request.getTopK() : 5;

        // 暂用 MySQL 全文检索 + LIKE 兜底
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getStatus, 1);

        // 简易中文停用词过滤，提取关键词
        String[] keywords = TextUtils.extractKeywords(query);

        // 关键字模糊匹配
        wrapper.and(w -> {
            w.like(KnowledgeDocument::getTitle, query)
             .or().like(KnowledgeDocument::getContent, query);
            // 分词搜索：去除停用词后的短语逐个匹配
            for (String word : keywords) {
                if (TextUtils.isValidKeyword(word)) {
                    w.or().like(KnowledgeDocument::getTitle, word)
                     .or().like(KnowledgeDocument::getContent, word);
                }
            }
        });

        if (StringUtils.hasText(request.getDeviceModel())) {
            wrapper.eq(KnowledgeDocument::getDeviceModel, request.getDeviceModel());
        }
        if (StringUtils.hasText(request.getFaultType())) {
            wrapper.eq(KnowledgeDocument::getFaultType, request.getFaultType());
        }
        if (request.getDocType() != null) {
            wrapper.eq(KnowledgeDocument::getDocType, request.getDocType());
        }

        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectPage(
                Page.of(0, Math.min(topK, 20)), wrapper).getRecords();

        // 记录检索历史
        saveHistory(query, docs.size());

        // 批量查询用户名
        Set<Long> userIds = docs.stream()
                .map(KnowledgeDocument::getCreateBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userNames.put(u.getId(), u.getRealName());
        }

        return docs.stream()
                .map(doc -> toItem(doc, userNames))
                .peek(item -> item.setScore(0.8)) // 无向量时给固定值
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<SearchResultItem> keywordSearch(String keyword, String deviceModel, long page, long size) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getStatus, 1);

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(KnowledgeDocument::getTitle, keyword)
                          .or().like(KnowledgeDocument::getContent, keyword));
        }
        if (StringUtils.hasText(deviceModel)) {
            wrapper.eq(KnowledgeDocument::getDeviceModel, deviceModel);
        }
        wrapper.orderByDesc(KnowledgeDocument::getCreateTime);

        Page<KnowledgeDocument> pageResult = knowledgeDocumentMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查询用户名
        Set<Long> userIds = pageResult.getRecords().stream()
                .map(KnowledgeDocument::getCreateBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userNames.put(u.getId(), u.getRealName());
        }
        List<SearchResultItem> items = pageResult.getRecords().stream()
                .map(doc -> toItem(doc, userNames)).collect(Collectors.toList());
        return PageResult.of(items, pageResult.getTotal(), page, size);
    }

    @Override
    public PageResult<SearchResultItem> searchByDevice(String model, long page, long size) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgeDocument::getStatus, 1)
               .eq(KnowledgeDocument::getDeviceModel, model)
               .orderByDesc(KnowledgeDocument::getCreateTime);

        Page<KnowledgeDocument> pageResult = knowledgeDocumentMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查询用户名
        Set<Long> userIds = pageResult.getRecords().stream()
                .map(KnowledgeDocument::getCreateBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userNames.put(u.getId(), u.getRealName());
        }
        List<SearchResultItem> items = pageResult.getRecords().stream()
                .map(doc -> toItem(doc, userNames)).collect(Collectors.toList());
        return PageResult.of(items, pageResult.getTotal(), page, size);
    }

    @Override
    public PageResult<SearchResultItem> listKnowledge(long page, long size, String deviceModel,
                                                       String faultType, Integer docType, Integer status) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(deviceModel)) {
            wrapper.eq(KnowledgeDocument::getDeviceModel, deviceModel);
        }
        if (StringUtils.hasText(faultType)) {
            wrapper.eq(KnowledgeDocument::getFaultType, faultType);
        }
        if (docType != null) {
            wrapper.eq(KnowledgeDocument::getDocType, docType);
        }
        if (status != null) {
            wrapper.eq(KnowledgeDocument::getStatus, status);
        } else {
            wrapper.eq(KnowledgeDocument::getStatus, 1);
        }
        wrapper.orderByDesc(KnowledgeDocument::getCreateTime);

        Page<KnowledgeDocument> pageResult = knowledgeDocumentMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量查询用户名
        Set<Long> userIds = pageResult.getRecords().stream()
                .map(KnowledgeDocument::getCreateBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            List<SysUser> users = sysUserMapper.selectBatchIds(userIds);
            for (SysUser u : users) userNames.put(u.getId(), u.getRealName());
        }
        List<SearchResultItem> items = pageResult.getRecords().stream()
                .map(doc -> toItem(doc, userNames)).collect(Collectors.toList());
        return PageResult.of(items, pageResult.getTotal(), page, size);
    }

    @Override
    public SearchResultItem getKnowledgeDetail(Long id) {
        KnowledgeDocument doc = knowledgeDocumentMapper.selectById(id);
        if (doc == null) {
            throw new BusinessException(404, "知识条目不存在");
        }
        SearchResultItem item = toItem(doc);
        item.setContent(doc.getContent()); // 详情返回完整内容
        return item;
    }

    @Override
    public PageResult<SearchHistoryVO> getSearchHistory(long page, long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        Page<SearchHistory> pageResult = searchHistoryMapper.selectPage(
                new Page<>(page, size),
                new LambdaQueryWrapper<SearchHistory>()
                        .eq(SearchHistory::getUserId, userId)
                        .orderByDesc(SearchHistory::getCreateTime)
        );
        List<SearchHistoryVO> vos = pageResult.getRecords().stream()
                .map(h -> {
                    SearchHistoryVO vo = new SearchHistoryVO();
                    vo.setId(h.getId());
                    vo.setSearchContent(h.getSearchContent());
                    vo.setResultCount(h.getResultCount());
                    vo.setCreateTime(h.getCreateTime() != null ? h.getCreateTime().toString() : null);
                    return vo;
                })
                .collect(Collectors.toList());
        return PageResult.of(vos, pageResult.getTotal(), page, size);
    }

    private void saveHistory(String content, int resultCount) {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            SearchHistory history = new SearchHistory();
            history.setUserId(userId);
            history.setSearchType(0);
            history.setSearchContent(content);
            history.setResultCount(resultCount);
            searchHistoryMapper.insert(history);
        } catch (Exception e) {
            log.warn("保存检索历史失败，不影响主流程", e);
        }
    }

    private SearchResultItem toItem(KnowledgeDocument doc) {
        SearchResultItem item = new SearchResultItem();
        item.setId(doc.getId());
        item.setTitle(doc.getTitle());
        // 列表返回摘要
        String content = doc.getContent();
        item.setContent(content != null && content.length() > 200
                ? content.substring(0, 200) + "..." : content);
        item.setDocType(doc.getDocType());
        item.setDocTypeName(DocTypeEnum.getName(doc.getDocType()));
        item.setDeviceModel(doc.getDeviceModel());
        item.setFaultType(doc.getFaultType());
        item.setFileUrl(doc.getFileUrl());
        item.setStatus(doc.getStatus());
        item.setCreateTime(doc.getCreateTime() != null ? doc.getCreateTime().toString() : null);
        item.setUpdateTime(doc.getUpdateTime() != null ? doc.getUpdateTime().toString() : null);
        // 解析创建人名称
        if (doc.getCreateBy() != null) {
            SysUser user = sysUserMapper.selectById(doc.getCreateBy());
            item.setCreateByName(user != null ? user.getRealName() : null);
        }
        return item;
    }

    private SearchResultItem toItem(KnowledgeDocument doc, Map<Long, String> userNameMap) {
        SearchResultItem item = toItem(doc);
        if (doc.getCreateBy() != null && userNameMap != null) {
            item.setCreateByName(userNameMap.get(doc.getCreateBy()));
        }
        return item;
    }

    @Override
    public List<Map<String, Object>> getHotKeywords() {
        // 优先从知识库中获取热门标题作为搜索关键词
        LambdaQueryWrapper<KnowledgeDocument> docWrapper = new LambdaQueryWrapper<>();
        docWrapper.select(KnowledgeDocument::getTitle)
                  .eq(KnowledgeDocument::getStatus, 1)
                  .orderByDesc(KnowledgeDocument::getCreateTime)
                  .last("LIMIT 10");
        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectList(docWrapper);

        if (!docs.isEmpty()) {
            return docs.stream()
                    .filter(d -> d.getTitle() != null && !d.getTitle().isEmpty())
                    .map(d -> Map.<String, Object>of("keyword", d.getTitle(), "count", 1))
                    .collect(Collectors.toList());
        }

        // 如果知识库为空，从检索历史中统计高频关键词
        LambdaQueryWrapper<SearchHistory> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(SearchHistory::getSearchContent);
        List<SearchHistory> histories = searchHistoryMapper.selectList(wrapper);

        return histories.stream()
                .filter(h -> h.getSearchContent() != null && !h.getSearchContent().isEmpty())
                .collect(Collectors.groupingBy(SearchHistory::getSearchContent, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(10)
                .map(entry -> Map.<String, Object>of("keyword", entry.getKey(), "count", entry.getValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Map<String, String>> getDeviceTypes() {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(KnowledgeDocument::getDeviceModel)
               .eq(KnowledgeDocument::getStatus, 1)
               .isNotNull(KnowledgeDocument::getDeviceModel);
        List<String> models = knowledgeDocumentMapper.selectList(wrapper).stream()
                .map(KnowledgeDocument::getDeviceModel)
                .distinct()
                .collect(Collectors.toList());

        // 返回 [{value, label}] 格式，无数据时使用默认列表
        if (models.isEmpty()) {
            models = List.of("压缩机", "泵", "电机", "变压器", "控制系统");
        }
        return models.stream().map(m -> {
            Map<String, String> entry = new java.util.LinkedHashMap<>();
            entry.put("value", m);
            entry.put("label", m);
            return entry;
        }).collect(Collectors.toList());
    }

    @Override
    @CacheEvict(value = "dashboard", key = "'stats'")
    public SearchResultItem createKnowledge(String title, String content, Integer docType,
                                             String deviceModel, String faultType) {
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setTitle(title);
        doc.setContent(content);
        doc.setDocType(docType != null ? docType : 0);
        doc.setDeviceModel(deviceModel);
        doc.setFaultType(faultType);
        doc.setStatus(1); // 默认已发布
        doc.setCreateBy(SecurityUtils.getCurrentUserId());
        doc.setVectorId("PENDING");
        int rows = knowledgeDocumentMapper.insert(doc);
        if (rows == 0) throw new BusinessException("新增知识失败");
        return toItem(doc);
    }

    @Override
    @CacheEvict(value = "dashboard", key = "'stats'")
    public SearchResultItem updateKnowledge(Long id, String title, String content, Integer docType,
                                             String deviceModel, String faultType) {
        KnowledgeDocument existing = knowledgeDocumentMapper.selectById(id);
        if (existing == null) throw new BusinessException(404, "知识文档不存在");
        existing.setTitle(title);
        existing.setContent(content);
        if (docType != null) existing.setDocType(docType);
        existing.setDeviceModel(deviceModel);
        existing.setFaultType(faultType);
        int rows = knowledgeDocumentMapper.updateById(existing);
        if (rows == 0) throw new BusinessException("更新知识失败");
        return toItem(knowledgeDocumentMapper.selectById(id));
    }

    @Override
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void deleteKnowledge(Long id) {
        KnowledgeDocument doc = knowledgeDocumentMapper.selectById(id);
        if (doc == null) throw new BusinessException(404, "文档不存在");
        doc.setDeleted(1);
        knowledgeDocumentMapper.updateById(doc);
    }

    @Override
    public void importLocalPdf(String filePath, String deviceModel) {
        try {
            PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(new FileSystemResource(filePath));
            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> documents = splitter.apply(pdfReader.get());
            
            for (int i = 0; i < documents.size(); i++) {
                Document doc = documents.get(i);
                KnowledgeDocument kd = new KnowledgeDocument();
                // 默认截取文件名的部分作为标题，避免过长
                String fileName = java.nio.file.Paths.get(filePath).getFileName().toString();
                kd.setTitle(fileName + " - 第 " + (i + 1) + " 部分");
                kd.setContent(doc.getContent());
                kd.setDocType(0); // 0 手册
                kd.setDeviceModel(deviceModel);
                kd.setStatus(1); // 已发布
                knowledgeDocumentMapper.insert(kd);
            }
            log.info("Successfully imported PDF {} with {} chunks.", filePath, documents.size());
        } catch (Exception e) {
            log.error("Failed to import PDF: " + filePath, e);
            throw new BusinessException(500, "导入失败: " + e.getMessage());
        }
    }

    @Override
    public String caseAnalyze(String faultDescription, String deviceModel, String faultCategory) {
        if (!StringUtils.hasText(faultDescription)) {
            throw new BusinessException(400, "请填写故障描述");
        }

        // 使用 ChatClient 调用 AI
        org.springframework.ai.chat.client.ChatClient chatClient = org.springframework.ai.chat.client.ChatClient.builder(
            new org.springframework.ai.openai.OpenAiChatModel(
                new org.springframework.ai.openai.api.OpenAiApi(
                    "https://api.deepseek.com",
                    "sk-bbec687ff17f429784dfc709fa7e4487"
                ),
                org.springframework.ai.openai.OpenAiChatOptions.builder()
                    .withModel("deepseek-chat")
                    .build()
            )
        ).build();

        String prompt = com.repair.ai.PromptTemplates.CASE_ANALYSIS_PROMPT
                .replace("{faultDescription}", faultDescription)
                .replace("{deviceModel}", StringUtils.hasText(deviceModel) ? deviceModel : "摩托车发动机")
                .replace("{faultCategory}", StringUtils.hasText(faultCategory) ? faultCategory : "未指定");

        try {
            String response = chatClient.prompt()
                    .system(prompt)
                    .user("请分析以下故障：" + faultDescription)
                    .call()
                    .content();
            return response;
        } catch (Exception e) {
            log.error("AI分析失败", e);
            throw new BusinessException(500, "AI分析服务暂时不可用");
        }
    }
}
