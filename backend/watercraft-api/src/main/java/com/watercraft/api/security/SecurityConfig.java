package com.watercraft.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 安全配置：无状态 JWT，401/403 统一返回 {@code Result} 形状的 JSON。
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    /** 无需登录即可访问的路径（不限方法） */
    private static final String[] PUBLIC_ANY = {
            "/health",
            "/auth/login",
            "/auth/logout",
            // 上传的图片要能被博客访客直接看到（静态资源由 WebMvcConfig 映射）
            "/uploads/**"
    };

    /**
     * 匿名可访问的 **GET** 接口（博客前台阅读）。
     *
     * <p>只放 GET：写接口仍然要登录 + 权限码。
     * 注意"访客只能看已发布"是在 BlogArticleController 里按登录态强制的，
     * 不在这里做 —— 这里只管有没有登录。
     */
    private static final String[] PUBLIC_GET = {
            "/blog/articles",
            "/blog/articles/stats",
            "/blog/articles/slug/**",
            "/blog/categories/**",
            "/blog/tags",
            // Wiki：列表与按 keyword 阅读；历史版本仍需登录
            "/wiki/entries",
            "/wiki/entries/*",
            // 生活记录：前台「生活」页要匿名可读
            "/life/moments",
            "/life/moments/*",
            // 作品与站点资料：前台匿名可读
            "/works",
            "/works/*",
            "/profile"
    };

    private final ObjectMapper objectMapper;

    public SecurityConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationFilter jwtFilter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers(PUBLIC_ANY).permitAll()
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, ex) ->
                                writeJson(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.FORBIDDEN)));

        return http.build();
    }

    private void writeJson(HttpServletResponse response, int httpStatus, ErrorCode errorCode)
            throws IOException {
        response.setStatus(httpStatus);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Result.fail(errorCode));
    }
}
