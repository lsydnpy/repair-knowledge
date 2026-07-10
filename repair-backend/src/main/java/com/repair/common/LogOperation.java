package com.repair.common;

import java.lang.annotation.*;

/**
 * 操作日志注解
 * 标注在 Controller 方法上，自动记录操作日志
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface LogOperation {

    /** 操作类型：CREATE/UPDATE/DELETE/QUERY/LOGIN/EXPORT */
    String type() default "";

    /** 操作描述 */
    String description() default "";
}
