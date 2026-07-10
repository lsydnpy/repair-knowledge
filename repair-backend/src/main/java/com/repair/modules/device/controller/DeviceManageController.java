package com.repair.modules.device.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.device.dto.DeviceVO;
import com.repair.modules.device.entity.Device;
import com.repair.modules.device.service.DeviceManageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class DeviceManageController {

    private final DeviceManageService deviceManageService;

    @GetMapping("/api/device/list")
    public Result<PageResult<DeviceVO>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String deviceType,
            @RequestParam(required = false) Integer riskLevel) {
        return Result.success(deviceManageService.listDevices(page, size, keyword, deviceType, riskLevel));
    }

    @GetMapping("/api/device/{id}")
    public Result<DeviceVO> detail(@PathVariable Long id) {
        return Result.success(deviceManageService.getDevice(id));
    }

    @PostMapping("/api/device")
    public Result<DeviceVO> create(@RequestBody Device device) {
        return Result.success(deviceManageService.createDevice(device));
    }

    @PutMapping("/api/device/{id}")
    public Result<DeviceVO> update(@PathVariable Long id, @RequestBody Device device) {
        return Result.success(deviceManageService.updateDevice(id, device));
    }

    @DeleteMapping("/api/device/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceManageService.deleteDevice(id);
        return Result.success();
    }

    @PostMapping("/api/device/refresh-score")
    public Result<Void> refreshScore() {
        deviceManageService.refreshAllScores();
        return Result.success();
    }
}
