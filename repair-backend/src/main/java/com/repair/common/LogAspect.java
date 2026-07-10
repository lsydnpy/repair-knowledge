package com.repair.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repair.modules.user.entity.SysLog;
import com.repair.modules.user.mapper.SysLogMapper;
import com.repair.security.SecurityUtils;
import com.repair.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/**
 * 操作日志 AOP 切面
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class LogAspect {

    private final SysLogMapper sysLogMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(logOperation)")
    public Object around(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long startTime = System.currentTimeMillis();
        Object result = null;
        String error = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable e) {
            error = e.getMessage();
            throw e;
        } finally {
            try {
                saveLog(joinPoint, logOperation, result, error, System.currentTimeMillis() - startTime);
            } catch (Exception e) {
                log.error("记录操作日志失败", e);
            }
        }
    }

    private void saveLog(ProceedingJoinPoint joinPoint, LogOperation logOperation,
                         Object result, String error, long duration) {
        SysLog sysLog = new SysLog();

        // 获取当前用户信息
        try {
            UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
            if (principal != null) {
                sysLog.setUserId(principal.getUserId());
                sysLog.setUsername(principal.getUsername());
            }
        } catch (Exception e) {
            // 未登录用户
            sysLog.setUsername("anonymous");
        }

        // 操作类型和描述
        sysLog.setActionType(logOperation.type());
        sysLog.setActionDesc(buildDescription(joinPoint, logOperation, error, duration));

        // 获取请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            sysLog.setIpAddress(getClientIp(request));
        }

        sysLog.setCreateTime(LocalDateTime.now());
        sysLogMapper.insert(sysLog);
    }

    private String buildDescription(ProceedingJoinPoint joinPoint, LogOperation logOperation,
                                    String error, long duration) {
        StringBuilder sb = new StringBuilder();
        sb.append(logOperation.description());

        // 方法名
        String methodName = joinPoint.getSignature().getName();
        sb.append(" [").append(methodName).append("]");

        // 耗时
        sb.append(" 耗时:").append(duration).append("ms");

        // 异常信息
        if (error != null) {
            sb.append(" 错误:").append(error);
        }

        return sb.toString();
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 多个代理时取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.substring(0, ip.indexOf(",")).trim();
        }
        return ip;
    }
}
