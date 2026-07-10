package com.repair.modules.knowledge.dto;

import lombok.Data;

/**
 * 检索结果条目
 */
@Data
public class SearchResultItem {

    private Long id;
    private String title;
    private String content;
    private Integer docType;
    private String docTypeName;
    private String deviceModel;
    private String faultType;
    private Double score;
    private String createTime;

    // ===== 详情扩展字段 =====
    private String fileUrl;
    private Integer status;
    private String createByName;
    private String updateTime;
}
