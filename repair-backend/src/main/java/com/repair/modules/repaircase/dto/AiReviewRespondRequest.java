package com.repair.modules.repaircase.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AiReviewRespondRequest {
    @NotNull(message = "审核项ID不能为空")
    private Long itemId;

    @NotNull(message = "回应状态不能为空")
    private Integer responseStatus; // 1已采纳/2已驳回

    private String adminResponse;   // 管理员回应内容
}
