package com.repair.modules.system.controller;

import com.repair.common.PageResult;
import com.repair.common.Result;
import com.repair.modules.system.service.SystemService;
import com.repair.modules.user.entity.SysLog;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统管理 Controller（管理员 + Dashboard 公开统计）
 */
@RestController
@RequiredArgsConstructor
public class SystemController {

    private final SystemService systemService;

    // ===== Dashboard =====

    @GetMapping("/api/system/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.success(systemService.getDashboard());
    }



    // ===== 系统配置 =====

    @GetMapping("/api/system/config")
    @PreAuthorize("hasRole('管理员')")
    public Result<Map<String, Object>> getConfigs() {
        return Result.success(systemService.getConfigs());
    }

    @PutMapping("/api/system/config")
    @PreAuthorize("hasRole('管理员')")
    public Result<String> updateConfigs(@RequestBody Map<String, Object> configs) {
        systemService.updateConfigs(configs);
        return Result.success("更新成功");
    }

    // ===== 操作日志 =====

    @GetMapping("/api/system/log")
    @PreAuthorize("hasRole('管理员')")
    public Result<PageResult<SysLog>> listLogs(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return Result.success(systemService.listLogs(page, size, userId, actionType, startDate, endDate));
    }
}
