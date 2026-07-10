package com.repair.modules.user.dto;

import lombok.Data;

/**
 * 登录响应
 */
@Data
public class LoginResponse {

    private String token;
    private Long expiresIn;
    private UserVO userInfo;

    public LoginResponse(String token, Long expiresIn, UserVO userInfo) {
        this.token = token;
        this.expiresIn = expiresIn;
        this.userInfo = userInfo;
    }
}
