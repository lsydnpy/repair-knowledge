package com.repair.security;

import com.repair.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 安全上下文工具类 — 获取当前登录用户信息
 */
@Component
public class SecurityUtils {

    /**
     * 获取当前用户主体（可能为 null）
     */
    public static UserPrincipal getCurrentUserPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal)) {
            return null;
        }
        return (UserPrincipal) auth.getPrincipal();
    }

    /**
     * 获取当前用户ID
     */
    public static Long getCurrentUserId() {
        UserPrincipal principal = getCurrentUserPrincipal();
        if (principal == null) {
            throw new BusinessException(401, "未登录");
        }
        return principal.getUserId();
    }

    /**
     * 获取当前用户名
     */
    public static String getCurrentUsername() {
        UserPrincipal principal = getCurrentUserPrincipal();
        if (principal == null) {
            throw new BusinessException(401, "未登录");
        }
        return principal.getUsername();
    }

    /**
     * 获取当前用户角色
     */
    public static int getCurrentRole() {
        UserPrincipal principal = getCurrentUserPrincipal();
        if (principal == null) {
            throw new BusinessException(401, "未登录");
        }
        return principal.getRole();
    }
}
