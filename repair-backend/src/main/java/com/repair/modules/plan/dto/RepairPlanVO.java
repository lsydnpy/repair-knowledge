package com.repair.modules.plan.dto;

import lombok.Data;

/**
 * 方案列表 VO — 含展示字段 repairLevelName, statusName, createByName
 */
@Data
public class RepairPlanVO {

    private Long id;
    private String planNo;
    private String deviceModel;
    private String faultType;
    private Integer repairLevel;
    private String repairLevelName;
    private Integer totalEstimatedTime;
    private Integer status;
    private String statusName;
    private Long createBy;
    private String createByName;
    private String createTime;
}
