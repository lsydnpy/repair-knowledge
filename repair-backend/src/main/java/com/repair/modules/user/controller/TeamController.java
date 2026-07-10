package com.repair.modules.user.controller;

import com.repair.common.LogOperation;
import com.repair.common.Result;
import com.repair.modules.user.dto.UserVO;
import com.repair.modules.user.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 班组管理 Controller（班组长专属）
 */
@RestController
@RequestMapping("/api/team")
@RequiredArgsConstructor
@Tag(name = "班组管理", description = "班组长管理自己的班组")
public class TeamController {

    private final SysUserService sysUserService;

    @GetMapping("/members")
    @PreAuthorize("hasRole('班组长')")
    @Operation(summary = "获取我的班组列表")
    public Result<List<UserVO>> getMyTeam() {
        return Result.success(sysUserService.getMyTeam());
    }

    @GetMapping("/available")
    @PreAuthorize("hasRole('班组长')")
    @Operation(summary = "搜索可添加的检修员")
    public Result<List<UserVO>> getAvailableWorkers(@RequestParam(required = false) String keyword) {
        return Result.success(sysUserService.getAvailableWorkers(keyword));
    }

    @PostMapping("/members/{userId}")
    @PreAuthorize("hasRole('班组长')")
    @LogOperation(type = "CREATE", description = "添加班组成员")
    @Operation(summary = "添加检修员到班组")
    public Result<Void> addTeamMember(@PathVariable Long userId) {
        sysUserService.addTeamMember(userId);
        return Result.success();
    }

    @DeleteMapping("/members/{userId}")
    @PreAuthorize("hasRole('班组长')")
    @LogOperation(type = "DELETE", description = "移除班组成员")
    @Operation(summary = "从班组移除检修员")
    public Result<Void> removeTeamMember(@PathVariable Long userId) {
        sysUserService.removeTeamMember(userId);
        return Result.success();
    }
}
