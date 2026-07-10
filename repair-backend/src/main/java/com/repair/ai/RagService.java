package com.repair.ai;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.TextUtils;
import com.repair.modules.knowledge.entity.KnowledgeDocument;
import com.repair.modules.knowledge.mapper.KnowledgeDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG 检索增强生成服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final KnowledgeDocumentMapper knowledgeDocumentMapper;

    /** 停用词 */
    private static final List<String> STOP_WORDS = Arrays.asList(
        "的", "与", "和", "怎么", "如何", "是什么", "为什么",
        "？", "?", "，", ",", "。", ".", "！", "!", " "
    );

    /**
     * 根据查询检索相关知识片段
     */
    public String retrieveContext(String query, int topK) {
        if (!StringUtils.hasText(query)) {
            return "暂无相关检修资料。";
        }

        // 构建搜索词列表
        List<String> searchTerms = new ArrayList<>();
        searchTerms.add(query); // 原始查询

        // 去除停用词，拆分成更短的词
        String cleaned = query;
        for (String sw : STOP_WORDS) {
            cleaned = cleaned.replace(sw, "|");
        }
        String[] parts = cleaned.split("\\|");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.length() >= 2 && !searchTerms.contains(trimmed)) {
                searchTerms.add(trimmed);
            }
        }

        // 进一步拆分：将长词拆成2-3字的子串
        List<String> subTerms = new ArrayList<>();
        for (String term : new ArrayList<>(searchTerms)) {
            if (term.length() > 3) {
                // 按2-3字滑动窗口拆分
                for (int i = 0; i <= term.length() - 2; i++) {
                    int end = Math.min(i + 3, term.length());
                    String sub = term.substring(i, end);
                    if (sub.length() >= 2 && !searchTerms.contains(sub) && !subTerms.contains(sub)) {
                        subTerms.add(sub);
                    }
                }
            }
        }
        searchTerms.addAll(subTerms);

        // 提取关键词
        String[] keywords = TextUtils.extractKeywords(query);
        for (String kw : keywords) {
            if (kw.length() >= 2 && !searchTerms.contains(kw)) {
                searchTerms.add(kw);
            }
        }

        // 添加反转词
        List<String> extraTerms = new ArrayList<>();
        for (String term : searchTerms) {
            if (term.length() >= 4) {
                int mid = term.length() / 2;
                String reversed = term.substring(mid) + term.substring(0, mid);
                if (!searchTerms.contains(reversed) && !extraTerms.contains(reversed)) {
                    extraTerms.add(reversed);
                }
            }
        }
        searchTerms.addAll(extraTerms);

        log.info("RAG搜索 - 原始查询: {}, 搜索词: {}", query, searchTerms);

        // 使用LambdaQueryWrapper进行搜索 - 只要有一个词匹配就返回
        List<KnowledgeDocument> docs = knowledgeDocumentMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<KnowledgeDocument>()
                        .eq(KnowledgeDocument::getStatus, 1)
                        .and(w -> {
                            for (String term : searchTerms) {
                                if (term.length() >= 1) {
                                    w.or(wrapper -> wrapper
                                        .like(KnowledgeDocument::getTitle, term)
                                        .or()
                                        .like(KnowledgeDocument::getContent, term)
                                    );
                                }
                            }
                        })
                        .last("LIMIT " + Math.min(topK, 20))
        );

        if (docs.isEmpty()) {
            return "暂无相关检修资料。";
        }

        log.info("RAG搜索结果: 找到{}条相关文档", docs.size());

        return docs.stream()
                .map(doc -> "【" + doc.getTitle() + "】\n" + doc.getContent())
                .collect(Collectors.joining("\n\n---\n\n"));
    }

}
