package com.repair.modules.repaircase.dto;

import lombok.Data;

/**
 * 案例提交响应 VO — 仅返回核心标识字段，对应 POST /api/case
 */
@Data
public class CaseSubmitVO {

    private Long id;
    private Integer status;
    private String statusName;
    private Integer aiReviewStatus;
}
