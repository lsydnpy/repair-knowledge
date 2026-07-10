package com.repair.modules.user.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.PageResult;
import com.repair.modules.user.dto.LoginRequest;
import com.repair.modules.user.dto.LoginResponse;
import com.repair.modules.user.dto.ChangePasswordRequest;
import com.repair.modules.user.dto.UserRequest;
import com.repair.modules.user.dto.UserVO;

import java.util.List;

/**
 * 用户服务接口
 */
public interface SysUserService {

    /** 登录 */
    LoginResponse login(LoginRequest request);

    /** 🔧 开发临时：重置所有用户密码 */
    void resetAllPasswords(String plainPassword);

    /** 获取当前用户信息 */
    UserVO getCurrentUserInfo();

    /** 分页查询用户列表（管理员） */
    PageResult<UserVO> listUsers(long page, long size, String keyword, Integer role, Integer status);

    /** 新增用户（管理员） */
    UserVO createUser(UserRequest request);

    /** 修改用户信息（管理员） */
    UserVO updateUser(Long id, UserRequest request);

    /** 修改密码 */
    void changePassword(ChangePasswordRequest request);

    /** 禁用/启用用户（管理员） */
    void updateStatus(Long id, Integer status);

    /** 删除用户（管理员） */
    void deleteUser(Long id);

    /** 更新当前用户个人信息 */
    UserVO updateProfile(String nickname, String phone, String avatar);

    /** 注册 */
    UserVO register(String username, String password, String realName, String phone);

    /** 登出 */
    void logout(String token);

    /** 获取当前班组长的团队成员列表 */
    List<UserVO> getMyTeam();

    /** 搜索可添加的检修员（role=2, 无班组长, 关键字匹配） */
    List<UserVO> getAvailableWorkers(String keyword);

    /** 添加成员到班组（最多5人） */
    void addTeamMember(Long userId);

    /** 从班组移除成员 */
    void removeTeamMember(Long userId);
}
