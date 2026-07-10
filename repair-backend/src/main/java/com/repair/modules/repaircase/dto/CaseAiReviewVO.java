package com.repair.modules.repaircase.dto;

import lombok.Data;

import java.util.List;

@Data
public class CaseAiReviewVO {
    private Integer aiReviewStatus;
    private String aiReviewStatusName;
    private List<AiReviewItemVO> items;
}
