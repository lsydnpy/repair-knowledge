package com.repair.modules.repaircase.dto;

import lombok.Data;

@Data
public class AiReviewItemVO {
    private Long id;
    private String reviewType;
    private String fieldName;
    private String issueDesc;
    private String suggestion;
    private String referenceSource;
    private String adminResponse;
    private Integer responseStatus;
}
