package com.repair.modules.correction.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI输出修正表
 */
@Data
@TableName("ai_correction")
public class AiCorrection {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 来源: 0检索结果 / 1AI对话 / 2作业方案 */
    private Integer sourceType;

    private Long sourceId;

    private String originalContent;

    private String correctedContent;

    private String correctionReason;

    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
