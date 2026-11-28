package com.watercraft.service;

import java.time.OffsetDateTime;
import java.util.Set;

/**
 * 认证：登录、构建当前用户上下文、写登录日志。
 */
public interface AuthService {

    /** 登录入参。account 可以是邮箱或用户名。 */
    record LoginCommand(String account, String password, String ip, String userAgent) {
    }

    /** 登录成功返回给前端的东西（token 同时会写进 HttpOnly Cookie） */
    record LoginResult(
            String token,
            String tokenType,
            OffsetDateTime expireAt,
            Long userId,
            String username,
            String nickname,
            String avatarUrl,
            Set<String> roles,
            Set<String> permissions
    ) {
    }

    /** 当前登录用户（作为 SecurityContext 的 principal） */
    record AuthUser(
            Long userId,
            String username,
            String nickname,
            String avatarUrl,
            Set<String> roles,
            Set<String> permissions
    ) {
    }

    LoginResult login(LoginCommand command);

    /** 每次请求根据 userId 重新装配权限（M1 未做缓存，M5 再加） */
    AuthUser buildAuthUser(Long userId);

    void recordLogin(Long userId, String username, String ip, String userAgent,
                     boolean success, String message);
}
