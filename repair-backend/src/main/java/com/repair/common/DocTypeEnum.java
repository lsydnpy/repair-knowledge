package com.repair.common;

/**
 * 文档类型枚举
 */
public enum DocTypeEnum {
    MANUAL(0, "手册"),
    CASE(1, "案例"),
    STANDARD(2, "标准");

    private final int code;
    private final String name;

    DocTypeEnum(int code, String name) { this.code = code; this.name = name; }

    public int getCode() { return code; }
    public String getName() { return name; }

    public static String getName(int code) {
        for (DocTypeEnum type : values()) {
            if (type.code == code) return type.name;
        }
        return "未知";
    }
}
