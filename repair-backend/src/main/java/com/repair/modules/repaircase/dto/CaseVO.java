package com.repair.modules.repaircase.dto;

import lombok.Data;

import java.util.List;

/**
 * 案例响应 VO — 仅暴露允许展示的字段
 */
@Data
public class CaseVO {

    private Long id;
    private String title;
    private String deviceModel;
    private String faultType;
    private String faultDesc;
    private String causeAnalysis;
    private String solution;
    private String experience;
    private List<String> images;
    private Integer status;
    private String statusName;
    private Long reviewerId;
    private String reviewComment;
    private String reviewTime;
    private Long createBy;
    private String createByName;
    private String createTime;
    private String updateTime;
    private Integer aiReviewStatus;
    private String aiReviewStatusName;
}
