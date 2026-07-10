package com.repair.modules.correction.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * AI 修正请求 DTO
 */
@Data
public class CorrectionRequest {

    @NotNull(message = "来源类型不能为空")
    private Integer sourceType;

    @NotNull(message = "来源ID不能为空")
    private Long sourceId;

    @NotBlank(message = "原始内容不能为空")
    private String originalContent;

    @NotBlank(message = "修正后内容不能为空")
    private String correctedContent;

    @NotBlank(message = "修正原因不能为空")
    private String correctionReason;
}
