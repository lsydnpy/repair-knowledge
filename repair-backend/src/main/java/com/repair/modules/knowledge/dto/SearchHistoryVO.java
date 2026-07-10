package com.repair.modules.knowledge.dto;

import lombok.Data;

/**
 * 检索历史 VO — 对应 GET /api/search/history
 */
@Data
public class SearchHistoryVO {

    private Long id;
    private String searchContent;
    private Integer resultCount;
    private String createTime;
}
