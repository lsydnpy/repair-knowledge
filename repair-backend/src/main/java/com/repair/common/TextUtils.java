package com.repair.common;

import java.util.Set;

/**
 * 文本处理工具类
 */
public class TextUtils {

    private static final Set<String> STOP_WORDS = Set.of(
        "的", "该", "怎么", "如何", "是什么", "为什么",
        "？", "?", "，", ",", "。", ".", "！", "!",
        "呢", "啊", "吗", "在", "了"
    );

    /** 从查询中提取关键词（去停用词，过滤短词） */
    public static String[] extractKeywords(String query) {
        String cleaned = query;
        for (String sw : STOP_WORDS) {
            cleaned = cleaned.replace(sw, " ");
        }
        return cleaned.trim().split("\\s+");
    }

    /** 判断词是否有效关键词（长度 >= 2） */
    public static boolean isValidKeyword(String word) {
        return word != null && word.length() >= 2;
    }
}
