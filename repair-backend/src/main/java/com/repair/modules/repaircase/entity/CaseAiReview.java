package com.repair.modules.repaircase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 审查记录表
 */
@Data
@TableName("case_ai_review")
public class CaseAiReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long caseId;

    private String reviewType;

    private String fieldName;

    private String issueDesc;

    private String suggestion;

    private String referenceSource;

    private String adminResponse;

    private Integer responseStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
