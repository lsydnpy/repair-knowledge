package com.repair.common;

/**
 * 角色枚举
 */
public enum RoleEnum {
    ADMIN(0, "管理员"),
    SUPERVISOR(1, "班组长"),
    WORKER(2, "检修员");

    private final int code;
    private final String name;

    RoleEnum(int code, String name) {
        this.code = code;
        this.name = name;
    }

    public int getCode() { return code; }
    public String getName() { return name; }

    public static String getName(int code) {
        for (RoleEnum role : values()) {
            if (role.code == code) return role.name;
        }
        return "未知";
    }
}
