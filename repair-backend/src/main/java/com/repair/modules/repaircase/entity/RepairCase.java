package com.repair.modules.repaircase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检修案例表
 */
@Data
@TableName("repair_case")
public class RepairCase {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String deviceModel;

    private String faultType;

    private String faultDesc;

    private String causeAnalysis;

    private String solution;

    private String experience;

    /** 图片URL列表(JSON) */
    private String images;

    /** 状态: 0草稿 / 1待审核 / 2已通过 / 3已驳回 */
    private Integer status;

    private Long reviewerId;

    private String reviewComment;

    private LocalDateTime reviewTime;

    /** AI审核状态: 0未审核/1审核中/2审核完成/3审核失败 */
    private Integer aiReviewStatus;

    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
