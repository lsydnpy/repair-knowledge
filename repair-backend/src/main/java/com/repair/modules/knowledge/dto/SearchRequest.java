package com.repair.modules.knowledge.dto;

import lombok.Data;

/**
 * 文本检索请求
 */
@Data
public class SearchRequest {

    private String query;
    private Integer topK;
    private String deviceModel;
    private String faultType;
    private Integer docType;
}
