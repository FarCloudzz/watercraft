package com.watercraft.common.result;

import java.io.Serializable;

/**
 * 统一响应包装。
 *
 * <pre>{@code
 * { "code": 200, "message": "ok", "data": { ... } }
 * }</pre>
 *
 * @param code    业务码，见 {@link ErrorCode}
 * @param message 提示信息，成功时为 {@code "ok"}
 * @param data    业务数据，失败时通常为 {@code null}
 */
public record Result<T>(int code, String message, T data) implements Serializable {

    public static <T> Result<T> ok(T data) {
        return new Result<>(ErrorCode.SUCCESS.code(), ErrorCode.SUCCESS.message(), data);
    }

    public static Result<Void> ok() {
        return new Result<>(ErrorCode.SUCCESS.code(), ErrorCode.SUCCESS.message(), null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.code(), errorCode.message(), null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return new Result<>(errorCode.code(), message, null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    public boolean success() {
        return this.code == ErrorCode.SUCCESS.code();
    }
}
