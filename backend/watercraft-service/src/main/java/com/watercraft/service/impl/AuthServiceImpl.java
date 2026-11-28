package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.SysLoginLog;
import com.watercraft.dao.entity.SysUser;
import com.watercraft.dao.mapper.SysLoginLogMapper;
import com.watercraft.dao.mapper.SysMenuMapper;
import com.watercraft.dao.mapper.SysUserMapper;
import com.watercraft.service.AuthService;
import com.watercraft.service.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);
    private static final int USER_AGENT_MAX = 500;

    private final SysUserMapper userMapper;
    private final SysMenuMapper menuMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    public AuthServiceImpl(SysUserMapper userMapper,
                           SysMenuMapper menuMapper,
                           SysLoginLogMapper loginLogMapper,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider tokenProvider) {
        this.userMapper = userMapper;
        this.menuMapper = menuMapper;
        this.loginLogMapper = loginLogMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
    }

    @Override
    @Transactional
    public LoginResult login(LoginCommand command) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .and(w -> w.eq(SysUser::getEmail, command.account())
                        .or()
                        .eq(SysUser::getUsername, command.account()))
                .last("limit 1"));

        // 账号不存在与密码错误返回同一个错误码，避免枚举账号
        if (user == null || !passwordEncoder.matches(command.password(), user.getPasswordHash())) {
            recordLogin(null, command.account(), command.ip(), command.userAgent(), false, "账号或密码错误");
            throw BizException.of(ErrorCode.LOGIN_FAILED);
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            recordLogin(user.getId(), user.getUsername(), command.ip(), command.userAgent(), false, "账号已被禁用");
            throw BizException.of(ErrorCode.ACCOUNT_DISABLED);
        }

        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setLastLoginAt(OffsetDateTime.now());
        userMapper.updateById(patch);

        recordLogin(user.getId(), user.getUsername(), command.ip(), command.userAgent(), true, "登录成功");

        AuthUser authUser = buildAuthUser(user.getId());
        String token = tokenProvider.createToken(user.getId(), user.getUsername());

        return new LoginResult(
                token,
                "Bearer",
                OffsetDateTime.now().plus(tokenProvider.ttl()),
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                authUser.roles(),
                authUser.permissions()
        );
    }

    @Override
    public AuthUser buildAuthUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw BizException.of(ErrorCode.UNAUTHORIZED, "用户不存在或已被删除");
        }
        List<String> roles = userMapper.selectRoleCodes(userId);
        List<String> permissions = menuMapper.selectPermissions(userId);

        return new AuthUser(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarUrl(),
                Set.copyOf(roles),
                Set.copyOf(permissions)
        );
    }

    @Override
    public void recordLogin(Long userId, String username, String ip, String userAgent,
                            boolean success, String message) {
        try {
            SysLoginLog entry = new SysLoginLog();
            entry.setUserId(userId);
            entry.setUsername(username);
            entry.setIp(ip);
            entry.setUserAgent(truncate(userAgent, USER_AGENT_MAX));
            entry.setSuccess(success);
            entry.setMessage(message);
            loginLogMapper.insert(entry);
        } catch (Exception e) {
            // 日志写失败不能影响登录本身
            log.warn("写登录日志失败：{}", e.getMessage());
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
