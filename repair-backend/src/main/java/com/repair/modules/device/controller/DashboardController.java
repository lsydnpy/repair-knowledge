package com.repair.modules.device.controller;

import com.repair.common.Result;
import com.repair.modules.device.dto.DashboardOverviewVO;
import com.repair.modules.device.mapper.DeviceMapper;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class DashboardController {

    private final DeviceMapper deviceMapper;
    private final RepairPlanMapper repairPlanMapper;

    @GetMapping("/api/dashboard/overview")
    public Result<DashboardOverviewVO> overview() {
        List<com.repair.modules.device.entity.Device> allDevices = deviceMapper.selectList(null);

        DashboardOverviewVO vo = new DashboardOverviewVO();
        vo.setTotalDevices((long) allDevices.size());
        vo.setRunningDevices(allDevices.stream().filter(d -> d.getStatus() == 1).count());
        vo.setWarningCount(allDevices.stream().filter(d -> d.getRiskLevel() == 2).count());
        vo.setDangerCount(allDevices.stream().filter(d -> d.getRiskLevel() == 3).count());

        double avg = allDevices.stream()
            .filter(d -> d.getHealthScore() != null)
            .mapToDouble(d -> d.getHealthScore().doubleValue())
            .average().orElse(0);
        vo.setAvgHealthScore(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue());

        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        long recentRepairs = repairPlanMapper.selectCount(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.repair.modules.plan.entity.RepairPlan>()
                .ge(com.repair.modules.plan.entity.RepairPlan::getCreateTime, weekAgo)
        );
        vo.setRecentRepairs(recentRepairs);

        long green = allDevices.stream().filter(d -> d.getRiskLevel() == 0).count();
        long yellow = allDevices.stream().filter(d -> d.getRiskLevel() == 1).count();
        long orange = allDevices.stream().filter(d -> d.getRiskLevel() == 2).count();
        long red = allDevices.stream().filter(d -> d.getRiskLevel() == 3).count();
        vo.setHealthDistribution(List.of(
            Map.of("name", "健康", "value", green),
            Map.of("name", "关注", "value", yellow),
            Map.of("name", "预警", "value", orange),
            Map.of("name", "危险", "value", red)
        ));

        return Result.success(vo);
    }
}
