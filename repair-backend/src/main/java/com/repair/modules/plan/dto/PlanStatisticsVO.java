package com.repair.modules.plan.dto;

import lombok.Data;
import java.util.List;

/**
 * 检修统计 VO — 对应 GET /api/plan/statistics
 */
@Data
public class PlanStatisticsVO {

    private Long totalPlans;
    private Long completedPlans;
    private Long inProgressPlans;
    private Double avgActualTime;
    private Double completionRate;

    private List<FaultTypeCount> topFaultTypes;

    @Data
    public static class FaultTypeCount {
        private String faultType;
        private Long count;
    }
}
