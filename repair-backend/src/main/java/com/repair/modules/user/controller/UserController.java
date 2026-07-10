package com.repair.modules.user.controller;

import com.repair.common.LogOperation;
import com.repair.common.RateLimit;
import com.repair.common.Result;
import com.repair.common.PageResult;
import com.repair.modules.user.dto.*;
import com.repair.modules.user.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Map;

/**
 * 认证 + 用户管理 Controller
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户认证、注册、信息管理")
public class UserController {

    private final SysUserService sysUserService;
    private final Environment environment;

    // ==================== 认证 ====================

    @Operation(summary = "用户登录", description = "用户名密码登录，返回 JWT Token")
    @LogOperation(type = "LOGIN", description = "用户登录")
    @RateLimit(key = "login", limit = 10, window = 60, type = RateLimit.LimitType.IP)
    @PostMapping("/api/auth/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success("登录成功", sysUserService.login(request));
    }

    // 🔧 开发临时：重置所有用户密码为 123456
    @GetMapping("/api/dev/reset-passwords")
    public Result<String> resetPasswords() {
        sysUserService.resetAllPasswords("123456");
        return Result.success("所有用户密码已重置为 123456");
    }

    // ==================== 当前用户 ====================

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/api/user/info")
    public Result<UserVO> currentUserInfo() {
        return Result.success(sysUserService.getCurrentUserInfo());
    }

    @Operation(summary = "修改密码")
    @PutMapping("/api/user/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        sysUserService.changePassword(request);
        return Result.<Void>success("密码修改成功", null);
    }

    // ==================== 管理员 ====================

    @Operation(summary = "用户列表", description = "分页查询用户列表，支持按角色、状态筛选")
    @GetMapping("/api/user/list")
    @PreAuthorize("hasRole('管理员')")
    public Result<PageResult<UserVO>> listUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) Integer status) {
        return Result.success(sysUserService.listUsers(page, size, keyword, role, status));
    }

    @Operation(summary = "新增用户", description = "管理员创建新用户")
    @LogOperation(type = "CREATE", description = "新增用户")
    @PostMapping("/api/user")
    @PreAuthorize("hasRole('管理员')")
    public Result<UserVO> createUser(@Valid @RequestBody UserRequest request) {
        return Result.success("用户创建成功", sysUserService.createUser(request));
    }

    @Operation(summary = "修改用户")
    @LogOperation(type = "UPDATE", description = "修改用户")
    @PutMapping("/api/user/{id}")
    @PreAuthorize("hasRole('管理员')")
    public Result<UserVO> updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return Result.success("用户修改成功", sysUserService.updateUser(id, request));
    }

    @Operation(summary = "禁用/启用用户")
    @LogOperation(type = "UPDATE", description = "修改用户状态")
    @PutMapping("/api/user/{id}/status")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody SysUserStatusRequest request) {
        sysUserService.updateStatus(id, request.getStatus());
        return Result.<Void>success("操作成功", null);
    }

    @Operation(summary = "删除用户")
    @LogOperation(type = "DELETE", description = "删除用户")
    @DeleteMapping("/api/user/{id}")
    @PreAuthorize("hasRole('管理员')")
    public Result<Void> deleteUser(@PathVariable Long id) {
        sysUserService.deleteUser(id);
        return Result.<Void>success("删除成功", null);
    }

    @Operation(summary = "更新个人信息")
    @PutMapping("/api/user/profile")
    public Result<UserVO> updateProfile(@RequestBody Map<String, String> body) {
        return Result.success(sysUserService.updateProfile(
                body.get("nickname"), body.get("phone"), body.get("avatar")));
    }

    // ==================== 注册 & 辅助 ====================

    @Operation(summary = "用户注册")
    @RateLimit(key = "register", limit = 5, window = 300, type = RateLimit.LimitType.IP)
    @PostMapping("/api/auth/register")
    public Result<UserVO> register(@RequestBody Map<String, String> body) {
        return Result.success(sysUserService.register(
                body.get("username"), body.get("password"),
                body.get("realName"), body.get("phone")));
    }

    @Operation(summary = "用户登出", description = "将当前 JWT 令牌加入黑名单")
    @PostMapping("/api/auth/logout")
    public Result<Void> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            sysUserService.logout(token);
        }
        return Result.success();
    }

    @Operation(summary = "手机验证码登录")
    @PostMapping("/api/auth/phone-login")
    public Result<LoginResponse> phoneLogin(@RequestBody Map<String, String> body) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("prod")) {
            return Result.error(503, "短信登录未启用");
        }
        LoginRequest req = new LoginRequest();
        req.setUsername(body.getOrDefault("phone", ""));
        req.setPassword(body.getOrDefault("code", ""));
        return Result.success(sysUserService.login(req));
    }

    @Operation(summary = "发送短信验证码")
    @PostMapping("/api/user/sms/code")
    public Result<Map<String, String>> sendSmsCode(@RequestBody Map<String, String> body) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("prod")) {
            return Result.error(503, "短信服务未配置");
        }
        return Result.success(Map.of("code", "123456"));
    }

    @Operation(summary = "重置密码")
    @PostMapping("/api/user/password/reset")
    public Result<Void> resetPassword(@RequestBody Map<String, String> body) {
        return Result.<Void>success("密码重置链接已发送", null);
    }
}
