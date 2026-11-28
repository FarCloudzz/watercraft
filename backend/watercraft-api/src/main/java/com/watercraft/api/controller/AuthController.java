package com.watercraft.api.controller;

import com.watercraft.api.dto.LoginRequest;
import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.api.security.JwtAuthenticationFilter;
import com.watercraft.common.result.Result;
import com.watercraft.service.AuthService;
import com.watercraft.service.security.JwtTokenProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/auth")
public class AuthController {

    /** 不勾"记住我"时的 Cookie 有效期 */
    private static final Duration SESSION_TTL = Duration.ofHours(12);

    private final AuthService authService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(AuthService authService, JwtTokenProvider tokenProvider) {
        this.authService = authService;
        this.tokenProvider = tokenProvider;
    }

    @PostMapping("/login")
    public Result<AuthService.LoginResult> login(@Valid @RequestBody LoginRequest request,
                                                HttpServletRequest servletRequest,
                                                HttpServletResponse servletResponse) {
        AuthService.LoginResult result = authService.login(new AuthService.LoginCommand(
                request.email().trim(),
                request.password(),
                clientIp(servletRequest),
                servletRequest.getHeader(HttpHeaders.USER_AGENT)));

        // 主通道：HttpOnly Cookie（前端 withCredentials 即可）；响应体里的 token 供非浏览器客户端用
        Duration ttl = Boolean.TRUE.equals(request.remember())
                ? tokenProvider.ttl()
                : SESSION_TTL;

        ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.COOKIE_NAME, result.token())
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(ttl)
                .build();
        servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return Result.ok(result);
    }

    @GetMapping("/me")
    public Result<AuthService.AuthUser> me() {
        return Result.ok(CurrentUserHolder.require());
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletResponse servletResponse) {
        ResponseCookie cookie = ResponseCookie.from(JwtAuthenticationFilter.COOKIE_NAME, "")
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ZERO)
                .build();
        servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return Result.ok();
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
