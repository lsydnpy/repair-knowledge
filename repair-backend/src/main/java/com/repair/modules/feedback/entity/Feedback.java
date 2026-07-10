package com.repair.modules.feedback.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 反馈评价表
 */
@Data
@TableName("feedback")
public class Feedback {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 来源类型: 0检索结果 / 1AI对话 / 2作业方案 */
    private Integer sourceType;

    private Long sourceId;

    /** 评分: 1差 / 2一般 / 3好 */
    private Integer rating;

    private String comment;

    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
