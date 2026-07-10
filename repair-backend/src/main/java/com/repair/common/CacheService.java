package com.repair.common;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 缓存工具服务 — 提供细粒度的缓存操作，防止缓存穿透和雪崩。
 *
 * 设计原则：
 * 1. 穿透防护：null 值以短 TTL 存储为 "__NULL__" 标记，避免缓存穿透
 * 2. 雪崩防护：每次写入时在 TTL 上添加 ±20% 随机抖动，避免大量键同时过期
 * 3. 降级：Redis 不可用时自动降级为直接计算值，不阻塞业务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final StringRedisTemplate redisTemplate;

    /** null 值标记 */
    private static final String NULL_MARKER = "__NULL__";

    /** 空值标记的 TTL（秒），短时间防止穿透即可 */
    private static final long NULL_MARKER_TTL_SECONDS = 30;

    /**
     * 从缓存获取，若不存在则通过 supplier 计算并存入缓存
     *
     * @param key       缓存键
     * @param supplier  值提供者（当缓存缺失时调用）
     * @param ttl       缓存 TTL 时长
     * @param unit      TTL 时间单位
     */
    public <T> T getOrSet(String key, Supplier<T> supplier, long ttl, TimeUnit unit) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                if (NULL_MARKER.equals(cached)) {
                    return null;
                }
                return (T) cached;
            }

            // 缓存未命中，计算值
            T value = supplier.get();

            // 存储到缓存，带 TTL 抖动防止雪崩
            long jitteredTtl = addJitter(unit.toSeconds(ttl));
            if (value == null) {
                redisTemplate.opsForValue().set(key, NULL_MARKER, NULL_MARKER_TTL_SECONDS, TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(key, value.toString(), jitteredTtl, TimeUnit.SECONDS);
            }

            return value;
        } catch (Exception e) {
            log.warn("Redis 操作异常，降级为直接计算值: {}", e.getMessage());
            return supplier.get();
        }
    }

    /**
     * 从缓存获取 String 值
     */
    public String getString(String key) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (NULL_MARKER.equals(cached)) {
                return null;
            }
            return cached;
        } catch (Exception e) {
            log.warn("Redis 读取异常，返回 null: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 设置 String 缓存值（带 TTL 抖动）
     */
    public void setString(String key, String value, long ttl, TimeUnit unit) {
        try {
            long jitteredTtl = addJitter(unit.toSeconds(ttl));
            redisTemplate.opsForValue().set(key, value, jitteredTtl, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Redis 写入异常 (key={}): {}", key, e.getMessage());
        }
    }

    /**
     * 主动移除缓存键
     */
    public void evict(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis 删除异常 (key={}): {}", key, e.getMessage());
        }
    }

    /**
     * 批量移除缓存键
     */
    public void evict(String... keys) {
        try {
            redisTemplate.delete(java.util.List.of(keys));
        } catch (Exception e) {
            log.warn("Redis 批量删除异常: {}", e.getMessage());
        }
    }

    /**
     * 为 TTL 添加 ±20% 随机抖动，防止缓存雪崩
     */
    private long addJitter(long baseTtlSeconds) {
        if (baseTtlSeconds <= 0) {
            return baseTtlSeconds;
        }
        double factor = 0.8 + Math.random() * 0.4; // 0.8 ~ 1.2
        return (long) (baseTtlSeconds * factor);
    }
}
