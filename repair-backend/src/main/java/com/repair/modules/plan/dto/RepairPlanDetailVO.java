package com.repair.modules.plan.dto;

import lombok.Data;

/**
 * 方案详情 VO — 含完整 planContent 与合规校验结果，对应 GET /api/plan/{id}
 */
@Data
public class RepairPlanDetailVO {

    private Long id;
    private String planNo;
    private String deviceModel;
    private String faultType;
    private String faultDesc;
    private Integer repairLevel;
    private String repairLevelName;
    private Integer totalEstimatedTime;
    private String planContent;
    private Integer status;
    private String statusName;
    private Long createBy;
    private String createByName;
    private String createTime;
}
