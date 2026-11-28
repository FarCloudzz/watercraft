package com.watercraft.api.security;

import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.service.AuthService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 SecurityContext 里取当前登录用户。
 *
 * <p>放在 api 层：service 层不应该知道 Spring Security 的上下文，
 * 它只接收 {@code userId} 这样的普通参数。
 */
public final class CurrentUserHolder {

    private CurrentUserHolder() {
    }

    /** 取当前用户，未登录抛 401 */
    public static AuthService.AuthUser require() {
        AuthService.AuthUser user = nullable();
        if (user == null) {
            throw BizException.of(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    /** 取当前用户，未登录返回 null */
    public static AuthService.AuthUser nullable() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthService.AuthUser user) {
            return user;
        }
        return null;
    }
}
