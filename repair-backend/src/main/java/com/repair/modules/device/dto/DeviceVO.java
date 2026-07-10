package com.repair.modules.device.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 设备 VO — 含展示字段 riskLevelName、scoreDetails
 */
@Data
public class DeviceVO {

    private Long id;
    private String deviceName;
    private String deviceModel;
    private String deviceType;
    private String manufacturer;
    private String installDate;
    private Integer warrantyYears;
    private BigDecimal healthScore;
    private Integer riskLevel;
    private String riskLevelName;
    private String lastRepairDate;
    private Integer totalRepairs;
    private Integer status;
    private List<ScoreDimension> scoreDetails;
    private String createTime;

    @Data
    public static class ScoreDimension {
        private String name;
        private BigDecimal score;
        private Integer weight;
        private BigDecimal deducted;
    }
}
