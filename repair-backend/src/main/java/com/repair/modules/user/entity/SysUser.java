package com.repair.modules.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户表
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String realName;

    private String phone;

    /** 角色: 0管理员 / 1班组长 / 2检修员 */
    private Integer role;

    /** 头像URL */
    private String avatar;

    /** 状态: 0禁用 / 1启用 */
    private Integer status;

    /** 所属班组长ID */
    private Long supervisorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
