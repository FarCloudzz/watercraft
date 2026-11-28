package com.watercraft.api.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录入参。
 *
 * @param email    邮箱或用户名（后端两者都认）
 * @param password 明文密码
 * @param remember 是否"记住我"：true 用 JWT 全时长 Cookie，false 用 12 小时
 */
public record LoginRequest(
        @NotBlank(message = "邮箱或用户名不能为空")
        String email,

        @NotBlank(message = "密码不能为空")
        String password,

        Boolean remember
) {
}
