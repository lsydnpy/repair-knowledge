package com.repair.modules.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BusinessException;
import com.repair.common.PageResult;
import com.repair.common.RoleEnum;
import com.repair.modules.user.dto.*;
import com.repair.modules.user.entity.SysUser;
import com.repair.modules.user.mapper.SysUserMapper;
import com.repair.modules.user.service.SysUserService;
import com.repair.security.JwtTokenProvider;
import com.repair.security.RedisTokenService;
import com.repair.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisTokenService redisTokenService;

    @Value("${jwt.expiration}")
    private long expiration;

    @Override
    public LoginResponse login(LoginRequest request) {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, request.getUsername())
        );
        if (user == null) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }

        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole());
        // 初始化活跃标记（滑动过期）
        redisTokenService.refreshUserActivity(user.getId());
        UserVO userVO = toVO(user);
        // expiresIn 返回秒
        return new LoginResponse(token, expiration / 1000, userVO);
    }

    @Override
    public UserVO getCurrentUserInfo() {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    public PageResult<UserVO> listUsers(long page, long size, String keyword, Integer role, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                            .or().like(SysUser::getRealName, keyword));
        }
        if (role != null) {
            wrapper.eq(SysUser::getRole, role);
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getCreateTime);

        Page<SysUser> pageResult = sysUserMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserVO> records = pageResult.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        return PageResult.of(records, pageResult.getTotal(), page, size);
    }

    @Override
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public UserVO createUser(UserRequest request) {
        // 用户名唯一性
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));
        if (count > 0) {
            throw new BusinessException(409, "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setRole(request.getRole() != null ? request.getRole() : 2);
        user.setStatus(1);

        int rows = sysUserMapper.insert(user);
        if (rows == 0) {
            throw new BusinessException("用户创建失败");
        }
        return toVO(user);
    }

    @Override
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public UserVO updateUser(Long id, UserRequest request) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // DTO 白名单映射：只更新允许修改的字段
        if (StringUtils.hasText(request.getRealName())) {
            user.setRealName(request.getRealName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getRole() != null) {
            user.setRole(request.getRole());
        }

        int rows = sysUserMapper.updateById(user);
        if (rows == 0) {
            throw new BusinessException("用户修改失败");
        }
        return toVO(sysUserMapper.selectById(id));
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        int rows = sysUserMapper.updateById(user);
        if (rows == 0) {
            throw new BusinessException("密码修改失败");
        }
        // 吊销该用户所有 token，强制重新登录
        redisTokenService.revokeAllUserTokens(userId);
    }

    @Override
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void updateStatus(Long id, Integer status) {
        if (status != 0 && status != 1) {
            throw new BusinessException(400, "状态值非法");
        }
        SysUser user = new SysUser();
        user.setId(id);
        user.setStatus(status);
        int rows = sysUserMapper.updateById(user);
        if (rows == 0) {
            throw new BusinessException(404, "用户不存在");
        }
        // 禁用用户时吊销其所有 token
        if (status == 0) {
            redisTokenService.revokeAllUserTokens(id);
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = "dashboard", key = "'stats'")
    public void deleteUser(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (user.getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException("不能删除自己");
        }
        // 删除用户前吊销其所有 token
        redisTokenService.revokeAllUserTokens(id);
        int rows = sysUserMapper.deleteById(id);
        if (rows == 0) {
            throw new BusinessException("删除失败");
        }
    }

    @Override
    @Transactional
    public UserVO updateProfile(String nickname, String phone, String avatar) {
        Long userId = SecurityUtils.getCurrentUserId();
        SysUser user = new SysUser();
        user.setId(userId);
        if (nickname != null) user.setRealName(nickname);
        if (phone != null) user.setPhone(phone);
        if (avatar != null) user.setAvatar(avatar);
        int rows = sysUserMapper.updateById(user);
        if (rows == 0) {
            throw new BusinessException(404, "用户不存在");
        }
        return toVO(sysUserMapper.selectById(userId));
    }

    @Override
    @Transactional
    public UserVO register(String username, String password, String realName, String phone) {
        // 检查用户名是否已存在
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName != null ? realName : username);
        user.setPhone(phone);
        user.setRole(2); // 默认检修员
        user.setStatus(1);
        int rows = sysUserMapper.insert(user);
        if (rows == 0) {
            throw new BusinessException("注册失败");
        }
        return toVO(user);
    }

    @Override
    public void logout(String token) {
        redisTokenService.revokeToken(token);
    }

    @Override
    @Transactional
    public void resetAllPasswords(String plainPassword) {
        String hash = passwordEncoder.encode(plainPassword);
        sysUserMapper.selectList(new LambdaQueryWrapper<>()).forEach(user -> {
            user.setPassword(hash);
            sysUserMapper.updateById(user);
        });
        log.info("All user passwords have been reset");
    }

    // ==== 班组管理 ====

    @Override
    public List<UserVO> getMyTeam() {
        Long supervisorId = SecurityUtils.getCurrentUserId();
        validateSupervisor(supervisorId);
        return sysUserMapper.selectList(
            new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getSupervisorId, supervisorId)
                .orderByAsc(SysUser::getCreateTime)
        ).stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public List<UserVO> getAvailableWorkers(String keyword) {
        Long supervisorId = SecurityUtils.getCurrentUserId();
        validateSupervisor(supervisorId);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
            .eq(SysUser::getRole, 2)
            .eq(SysUser::getStatus, 1)
            .isNull(SysUser::getSupervisorId);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                .or().like(SysUser::getRealName, keyword));
        }
        return sysUserMapper.selectList(wrapper.orderByAsc(SysUser::getCreateTime))
            .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addTeamMember(Long userId) {
        Long supervisorId = SecurityUtils.getCurrentUserId();
        validateSupervisor(supervisorId);

        // 检查班组上限
        long count = sysUserMapper.selectCount(
            new LambdaQueryWrapper<SysUser>().eq(SysUser::getSupervisorId, supervisorId));
        if (count >= 5) {
            throw new BusinessException(400, "班组人数已达上限（5人）");
        }

        // 验证目标用户
        SysUser worker = sysUserMapper.selectById(userId);
        if (worker == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (worker.getRole() != 2) {
            throw new BusinessException(400, "只能添加检修员到班组");
        }
        if (worker.getSupervisorId() != null) {
            throw new BusinessException(400, "该检修员已属于其他班组");
        }

        worker.setSupervisorId(supervisorId);
        sysUserMapper.updateById(worker);
    }

    @Override
    @Transactional
    public void removeTeamMember(Long userId) {
        Long supervisorId = SecurityUtils.getCurrentUserId();
        validateSupervisor(supervisorId);

        SysUser worker = sysUserMapper.selectById(userId);
        if (worker == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (!supervisorId.equals(worker.getSupervisorId())) {
            throw new BusinessException(400, "该检修员不属于您的班组");
        }

        worker.setSupervisorId(null);
        sysUserMapper.updateById(worker);
    }

    /**
     * 验证当前用户是否为班组长
     */
    private void validateSupervisor(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "未登录");
        }
        if (user.getRole() != 1) {
            throw new BusinessException(403, "仅班组长可管理班组");
        }
    }

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setRoleName(RoleEnum.getName(user.getRole()));
        vo.setStatus(user.getStatus());
        vo.setSupervisorId(user.getSupervisorId());
        if (user.getSupervisorId() != null) {
            SysUser supervisor = sysUserMapper.selectById(user.getSupervisorId());
            vo.setSupervisorName(supervisor != null ? supervisor.getRealName() : null);
        }
        vo.setCreateTime(user.getCreateTime() != null ? user.getCreateTime().toString() : null);
        return vo;
    }
}
