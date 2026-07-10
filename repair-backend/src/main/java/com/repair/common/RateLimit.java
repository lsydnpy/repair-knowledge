package com.repair.common;

import java.lang.annotation.*;
import java.util.concurrent.TimeUnit;

/**
 * 接口限流注解
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /** 限流 key 前缀 */
    String key() default "";

    /** 时间窗口内最大请求数 */
    int limit() default 10;

    /** 时间窗口（秒） */
    int window() default 60;

    /** 限流类型：IP / USER / GLOBAL */
    LimitType type() default LimitType.IP;

    enum LimitType {
        /** 按 IP 限流 */
        IP,
        /** 按用户限流 */
        USER,
        /** 全局限流 */
        GLOBAL
    }
}
