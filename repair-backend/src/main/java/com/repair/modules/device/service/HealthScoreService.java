package com.repair.modules.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.mapper.DeviceMapper;
import com.repair.modules.plan.entity.RepairPlan;
import com.repair.modules.plan.mapper.RepairPlanMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthScoreService {

    private final DeviceMapper deviceMapper;
    private final RepairPlanMapper repairPlanMapper;

    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledRefresh() {
        log.info("开始定时刷新设备健康评分");
        List<Device> devices = deviceMapper.selectList(null);
        for (Device device : devices) {
            try {
                refreshScore(device);
            } catch (Exception e) {
                log.error("刷新设备 {} 健康分失败", device.getId(), e);
            }
        }
        log.info("设备健康评分刷新完成，共{}台", devices.size());
    }

    public void refreshScore(Device device) {
        double score = 100.0;

        // 1. 设备年龄扣分（权重25%）
        if (device.getInstallDate() != null) {
            long months = ChronoUnit.MONTHS.between(device.getInstallDate(), LocalDate.now());
            if (months > 12) {
                long extraYears = (months - 12) / 12;
                double ageDeduction = Math.min(extraYears * 5.0, 25.0);
                score -= ageDeduction;
            }
        }

        // 2. 维修频率扣分（权重30%）
        LocalDate twoYearsAgo = LocalDate.now().minusYears(2);
        long recentRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        double repairDeduction = Math.min(recentRepairs * 8.0, 30.0);
        score -= repairDeduction;

        // 3. 最近维修扣分（权重20%）
        if (device.getLastRepairDate() != null) {
            long daysSinceRepair = ChronoUnit.DAYS.between(device.getLastRepairDate(), LocalDate.now());
            if (daysSinceRepair <= 30) {
                score -= 10.0;
            } else if (daysSinceRepair <= 90) {
                score -= 5.0;
            }
        }

        // 4. 故障严重度（权重25%）
        long emergencyRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .eq(RepairPlan::getRepairLevel, 2)
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        long overhaulRepairs = repairPlanMapper.selectCount(
            new LambdaQueryWrapper<RepairPlan>()
                .eq(RepairPlan::getDeviceModel, device.getDeviceModel())
                .eq(RepairPlan::getRepairLevel, 1)
                .ge(RepairPlan::getCreateTime, twoYearsAgo.atStartOfDay())
        );
        double severityDeduction = Math.min(emergencyRepairs * 10.0 + overhaulRepairs * 5.0, 25.0);
        score -= severityDeduction;

        score = Math.max(0, Math.min(100, score));
        device.setHealthScore(BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP));

        if (score >= 80) device.setRiskLevel(0);
        else if (score >= 60) device.setRiskLevel(1);
        else if (score >= 40) device.setRiskLevel(2);
        else device.setRiskLevel(3);

        device.setTotalRepairs((int) recentRepairs);
        deviceMapper.updateById(device);
    }
}
