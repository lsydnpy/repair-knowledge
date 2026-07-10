package com.repair.modules.plan.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 检修方案表
 */
@Data
@TableName("repair_plan")
public class RepairPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String planNo;

    private String deviceModel;

    private String faultType;

    private String faultDesc;

    /** 检修等级: 0日常 / 1大修 / 2紧急 */
    private Integer repairLevel;

    /** 方案内容(JSON) */
    private String planContent;

    private Integer totalTime;

    /** 状态: 0生成中 / 1待执行 / 2执行中 / 3已完成 */
    private Integer status;

    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
