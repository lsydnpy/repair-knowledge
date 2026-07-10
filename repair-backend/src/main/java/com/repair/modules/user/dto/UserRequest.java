package com.repair.modules.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增/修改用户请求（DTO 白名单，不暴露内部字段）
 */
@Data
public class UserRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度3-50字符")
    private String username;

    @Size(min = 6, max = 20, message = "密码长度6-20字符")
    private String password;

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "姓名不超过50字符")
    private String realName;

    @Size(max = 20, message = "手机号不超过20字符")
    private String phone;

    /** 角色: 0管理员 / 1班组长 / 2检修员 */
    private Integer role;

    /** 状态: 0禁用 / 1启用 */
    private Integer status;
}
