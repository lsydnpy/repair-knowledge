package com.repair.modules.device.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 设备表
 */
@Data
@TableName("device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceName;

    private String deviceModel;

    private String deviceType;

    private String manufacturer;

    private LocalDate installDate;

    private Integer warrantyYears;

    private BigDecimal healthScore;

    private Integer riskLevel;

    private LocalDate lastRepairDate;

    private Integer totalRepairs;

    /** 状态: 0正常 / 1告警 / 2危险 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
