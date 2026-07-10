package com.repair.common;

import com.repair.security.SecurityUtils;
import com.repair.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * 接口限流 AOP 切面
 * 基于 Redis 的滑动窗口限流
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final StringRedisTemplate redisTemplate;

    private static final String RATE_LIMIT_PREFIX = "rate_limit:";

    // Lua 脚本：原子性地检查并增加计数
    private static final String LUA_SCRIPT =
        "local key = KEYS[1]\n" +
        "local limit = tonumber(ARGV[1])\n" +
        "local window = tonumber(ARGV[2])\n" +
        "local current = tonumber(redis.call('GET', key) or '0')\n" +
        "if current >= limit then\n" +
        "    return 0\n" +
        "else\n" +
        "    current = redis.call('INCR', key)\n" +
        "    if current == 1 then\n" +
        "        redis.call('EXPIRE', key, window)\n" +
        "    end\n" +
        "    return 1\n" +
        "end";

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        String rateLimitKey = buildKey(joinPoint, rateLimit);

        try {
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(LUA_SCRIPT, Long.class);
            Long result = redisTemplate.execute(redisScript,
                Collections.singletonList(rateLimitKey),
                String.valueOf(rateLimit.limit()),
                String.valueOf(rateLimit.window()));

            if (result == null || result == 0L) {
                throw new BusinessException(429, "请求过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Redis 限流不可用，跳过限流检查: {}", e.getMessage());
        }

        return joinPoint.proceed();
    }

    private String buildKey(ProceedingJoinPoint joinPoint, RateLimit rateLimit) {
        StringBuilder key = new StringBuilder(RATE_LIMIT_PREFIX);

        // 添加自定义前缀
        if (rateLimit.key() != null && !rateLimit.key().isEmpty()) {
            key.append(rateLimit.key()).append(":");
        }

        // 根据限流类型添加标识
        switch (rateLimit.type()) {
            case IP:
                key.append(getClientIp()).append(":");
                break;
            case USER:
                UserPrincipal principal = SecurityUtils.getCurrentUserPrincipal();
                if (principal != null) {
                    key.append(principal.getUserId()).append(":");
                }
                break;
            case GLOBAL:
                break;
        }

        // 添加方法名
        String methodName = joinPoint.getSignature().getName();
        key.append(methodName);

        return key.toString();
    }

    private String getClientIp() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "unknown";
        }
        HttpServletRequest request = attributes.getRequest();
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.substring(0, ip.indexOf(",")).trim();
        }
        return ip;
    }
}
