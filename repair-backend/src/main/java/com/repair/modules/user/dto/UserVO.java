package com.repair.modules.user.dto;

import lombok.Data;

/**
 * 用户展示VO（前端不暴露密码）
 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String avatar;
    private Integer role;
    private String roleName;
    private Integer status;
    private Long supervisorId;
    private String supervisorName;
    private String createTime;
}
