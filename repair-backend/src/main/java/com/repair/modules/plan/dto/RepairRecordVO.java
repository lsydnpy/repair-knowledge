package com.repair.modules.plan.dto;

import lombok.Data;

/**
 * 检修记录 VO — 含方案关联字段 planNo, deviceModel 等
 */
@Data
public class RepairRecordVO {

    private Long id;
    private Long planId;
    private String planNo;
    private String deviceModel;
    private String faultType;
    private Long executorId;
    private String executorName;
    private String startTime;
    private String endTime;
    private Integer estimatedTime;
    private Integer actualTime;
    private Integer status;
    private String statusName;
    private String remark;
    private String createTime;
}
