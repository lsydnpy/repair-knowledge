package com.repair.modules.device.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 仪表盘概览 VO
 */
@Data
public class DashboardOverviewVO {

    private Long totalDevices;
    private Long runningDevices;
    private Double avgHealthScore;
    private String trend;
    private Long warningCount;
    private Long dangerCount;
    private Long recentRepairs;
    private List<Map<String, Object>> healthDistribution;
    private List<Map<String, Object>> riskDistribution;
}
