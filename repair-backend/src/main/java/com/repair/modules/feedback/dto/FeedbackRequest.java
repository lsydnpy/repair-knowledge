package com.repair.modules.feedback.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 反馈提交请求 DTO
 */
@Data
public class FeedbackRequest {

    @NotNull(message = "来源类型不能为空")
    private Integer sourceType;

    @NotNull(message = "来源ID不能为空")
    private Long sourceId;

    @NotNull(message = "评分不能为空")
    @Min(1) @Max(3)
    private Integer rating;

    private String comment;
}
