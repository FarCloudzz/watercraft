package com.watercraft.common.exception;

import com.watercraft.common.result.ErrorCode;

/**
 * 业务异常。由 {@code GlobalExceptionHandler} 统一转换为 {@code Result}。
 *
 * <p>只有"可预期的业务失败"才抛这个异常；真正的程序错误让它自然冒泡成 500。
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(ErrorCode.BAD_REQUEST.code(), message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode.code(), errorCode.message());
    }

    public static BizException of(ErrorCode errorCode, String message) {
        return new BizException(errorCode.code(), message);
    }

    /** 业务异常不需要堆栈，省掉填充开销 */
    @Override
    public synchronized Throwable fillInStackTrace() {
        return this;
    }
}
