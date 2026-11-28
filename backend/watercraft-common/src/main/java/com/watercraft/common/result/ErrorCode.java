package com.watercraft.common.result;

/**
 * 业务错误码。
 *
 * <p>约定：{@code code} 是<b>业务码</b>而非 HTTP 状态码；成功时 HTTP 恒为 200，
 * 前端按 {@code code === 200} 判定。仅 401 / 403 / 429 会同时改变 HTTP 状态，
 * 便于反向代理与浏览器做行为处理。
 */
public enum ErrorCode {

    SUCCESS(200, "ok"),

    BAD_REQUEST(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "版本冲突，内容已被修改"),
    TOO_MANY_REQUESTS(429, "请求过于频繁"),
    INTERNAL_ERROR(500, "服务端异常"),

    /** 以下为业务细分码，从 1000 起 */
    LOGIN_FAILED(1001, "账号或密码错误"),
    ACCOUNT_DISABLED(1002, "账号已被禁用"),
    DUPLICATE_KEYWORD(1003, "关键词已存在"),
    DUPLICATE_SLUG(1004, "访问路径已存在"),
    DUPLICATE_USERNAME(1005, "用户名已存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }
}
