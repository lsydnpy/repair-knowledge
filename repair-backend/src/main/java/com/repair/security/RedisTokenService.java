package com.repair.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的 Token 黑名单服务
 */
@Slf4j
@Service
public class RedisTokenService {

    private final StringRedisTemplate redisTemplate;
    private final SecretKey secretKey;
    private final long jwtExpiration;

    private static final String BLACKLIST_PREFIX = "jwt:blacklist:";
    private static final String USER_TOKEN_PREFIX = "jwt:user:";
    private static final String ACTIVE_PREFIX = "jwt:active:";
    private static final long ACTIVE_TTL_SECONDS = 1800;

    public RedisTokenService(StringRedisTemplate redisTemplate,
                             @Value("${jwt.secret}") String secret,
                             @Value("${jwt.expiration}") long jwtExpiration) {
        this.redisTemplate = redisTemplate;
        this.jwtExpiration = jwtExpiration;
        byte[] keyBytes = Base64.getDecoder().decode(secret);
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 将 token 加入黑名单（登出/禁用/改密码时调用）
     */
    public void revokeToken(String token) {
        try {
            long remainingMs = getTokenRemainingMs(token);
            if (remainingMs > 0) {
                redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + token, "1", remainingMs, TimeUnit.MILLISECONDS);
            }
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过令牌撤销: {}", e.getMessage());
        }
    }

    /**
     * 将用户所有 token 加入黑名单（禁用用户时调用）
     */
    public void revokeAllUserTokens(Long userId) {
        try {
            redisTemplate.opsForValue().set(
                USER_TOKEN_PREFIX + userId, "revoked", jwtExpiration, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过用户令牌撤销: {}", e.getMessage());
        }
    }

    /**
     * 检查 token 是否已被吊销
     */
    public boolean isTokenRevoked(String token) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + token));
        } catch (Exception e) {
            log.warn("Redis 不可用，假设令牌未撤销: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查用户是否被禁用
     */
    public boolean isUserRevoked(Long userId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(USER_TOKEN_PREFIX + userId));
        } catch (Exception e) {
            log.warn("Redis 不可用，假设用户未被撤销: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 标记用户活跃（刷新滑动过期 TTL）
     */
    public void refreshUserActivity(Long userId) {
        try {
            if (userId != null) {
                redisTemplate.opsForValue().set(
                    ACTIVE_PREFIX + userId, "1", ACTIVE_TTL_SECONDS, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            log.warn("Redis 不可用，跳过活跃标记: {}", e.getMessage());
        }
    }

    /**
     * 检查用户活跃会话是否过期
     */
    public boolean isUserActive(Long userId) {
        try {
            return userId != null && Boolean.TRUE.equals(redisTemplate.hasKey(ACTIVE_PREFIX + userId));
        } catch (Exception e) {
            log.warn("Redis 不可用，假设用户活跃: {}", e.getMessage());
            return true;
        }
    }

    /**
     * 计算 token 剩余毫秒数
     */
    private long getTokenRemainingMs(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            long expireMs = claims.getExpiration().getTime();
            return Math.max(0, expireMs - System.currentTimeMillis());
        } catch (Exception e) {
            return 0;
        }
    }
}
