package com.repair.modules.plan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检修记录表
 */
@Data
@TableName("repair_record")
public class RepairRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long planId;

    private Long executorId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 各步骤执行详情(JSON) */
    private String stepDetails;

    private Integer actualTime;

    private String remark;

    /** 状态: 0进行中 / 1已完成 / 2已中断 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
