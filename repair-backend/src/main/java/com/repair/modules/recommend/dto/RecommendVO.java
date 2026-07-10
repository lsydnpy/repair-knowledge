package com.repair.modules.recommend.dto;

import lombok.Data;

@Data
public class RecommendVO {
    private Long id;
    private String type;       // case / plan / knowledge
    private String title;
    private String deviceModel;
    private String faultType;
    private String summary;
    private String createTime;
}
