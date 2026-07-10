package com.repair.modules.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.modules.device.dto.DeviceVO;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DeviceManageService {

    private final DeviceMapper deviceMapper;
    private final HealthScoreService healthScoreService;

    public PageResult<DeviceVO> listDevices(long page, long size, String keyword,
                                            String deviceType, Integer riskLevel) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Device::getDeviceName, keyword)
                .or().like(Device::getDeviceModel, keyword));
        }
        if (StringUtils.hasText(deviceType)) wrapper.eq(Device::getDeviceType, deviceType);
        if (riskLevel != null) wrapper.eq(Device::getRiskLevel, riskLevel);
        wrapper.orderByAsc(Device::getHealthScore);

        Page<Device> pg = deviceMapper.selectPage(new Page<>(page, size), wrapper);
        List<DeviceVO> vos = pg.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(vos, pg.getTotal(), page, size);
    }

    public DeviceVO getDevice(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) throw new BusinessException(404, "设备不存在");
        DeviceVO vo = toVO(device);

        List<DeviceVO.ScoreDimension> details = new ArrayList<>();
        double ageScore = calcAgeScore(device);
        double repairFreq = calcRepairFreqScore(device);
        double recentRepair = calcRecentRepairScore(device);
        double severity = calcSeverityScore(device);

        details.add(dim("设备年龄", 25, ageScore));
        details.add(dim("维修频率", 30, repairFreq));
        details.add(dim("最近维修", 20, recentRepair));
        details.add(dim("故障严重度", 25, severity));
        vo.setScoreDetails(details);

        return vo;
    }

    public DeviceVO createDevice(Device device) {
        if (!StringUtils.hasText(device.getDeviceName())) throw new BusinessException(400, "设备名称不能为空");
        if (!StringUtils.hasText(device.getDeviceModel())) throw new BusinessException(400, "设备型号不能为空");
        device.setHealthScore(BigDecimal.valueOf(100));
        device.setRiskLevel(0);
        device.setStatus(1);
        device.setTotalRepairs(0);
        deviceMapper.insert(device);
        return toVO(device);
    }

    public DeviceVO updateDevice(Long id, Device device) {
        Device existing = deviceMapper.selectById(id);
        if (existing == null) throw new BusinessException(404, "设备不存在");
        device.setId(id);
        deviceMapper.updateById(device);
        healthScoreService.refreshScore(deviceMapper.selectById(id));
        return toVO(deviceMapper.selectById(id));
    }

    public void deleteDevice(Long id) {
        if (deviceMapper.selectById(id) == null) throw new BusinessException(404, "设备不存在");
        deviceMapper.deleteById(id);
    }

    public void refreshAllScores() {
        List<Device> all = deviceMapper.selectList(null);
        for (Device d : all) healthScoreService.refreshScore(d);
    }

    private DeviceVO toVO(Device d) {
        if (d == null) return null;
        DeviceVO vo = new DeviceVO();
        vo.setId(d.getId());
        vo.setDeviceName(d.getDeviceName());
        vo.setDeviceModel(d.getDeviceModel());
        vo.setDeviceType(d.getDeviceType());
        vo.setManufacturer(d.getManufacturer());
        vo.setInstallDate(d.getInstallDate() != null ? d.getInstallDate().toString() : null);
        vo.setWarrantyYears(d.getWarrantyYears());
        vo.setHealthScore(d.getHealthScore());
        vo.setRiskLevel(d.getRiskLevel());
        vo.setRiskLevelName(getRiskLevelName(d.getRiskLevel()));
        vo.setLastRepairDate(d.getLastRepairDate() != null ? d.getLastRepairDate().toString() : null);
        vo.setTotalRepairs(d.getTotalRepairs());
        vo.setStatus(d.getStatus());
        vo.setCreateTime(d.getCreateTime() != null ? d.getCreateTime().toString() : null);
        return vo;
    }

    private String getRiskLevelName(Integer level) {
        if (level == null) return "未知";
        return switch (level) {
            case 0 -> "正常";
            case 1 -> "关注";
            case 2 -> "预警";
            case 3 -> "危险";
            default -> "未知";
        };
    }

    private DeviceVO.ScoreDimension dim(String name, int weight, double remain) {
        DeviceVO.ScoreDimension d = new DeviceVO.ScoreDimension();
        d.setName(name);
        d.setWeight(weight);
        d.setScore(BigDecimal.valueOf(remain).setScale(2, RoundingMode.HALF_UP));
        d.setDeducted(BigDecimal.valueOf(Math.max(0, weight - remain)).setScale(2, RoundingMode.HALF_UP));
        return d;
    }

    private double calcAgeScore(Device device) {
        if (device.getInstallDate() == null) return 25;
        long months = ChronoUnit.MONTHS.between(device.getInstallDate(), LocalDate.now());
        return Math.max(0, 25 - Math.max(0, (months - 12) / 12 * 5));
    }

    private double calcRepairFreqScore(Device device) {
        long count = Optional.ofNullable(device.getTotalRepairs()).orElse(0);
        return Math.max(0, 30 - count * 8);
    }

    private double calcRecentRepairScore(Device device) {
        if (device.getLastRepairDate() == null) return 20;
        long days = ChronoUnit.DAYS.between(device.getLastRepairDate(), LocalDate.now());
        if (days <= 30) return 10;
        if (days <= 90) return 15;
        return 20;
    }

    private double calcSeverityScore(Device device) {
        return 25;
    }
}
