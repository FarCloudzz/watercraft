package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;

/**
 * 日志查询（只读）。
 *
 * <p>登录日志由 {@code AuthService} 写入；操作日志表目前没有写入方，
 * 查询接口先按表结构提供，接上 AOP 记录后就有数据了。
 */
public interface LogService {

    record LoginLogRow(
            Long id,
            Long userId,
            String username,
            String ip,
            String userAgent,
            boolean success,
            String message,
            OffsetDateTime createdAt
    ) {
    }

    record OperLogRow(
            Long id,
            Long userId,
            String username,
            String module,
            String action,
            String method,
            String uri,
            Integer costMs,
            boolean success,
            String ip,
            OffsetDateTime createdAt
    ) {
    }

    PageResult<LoginLogRow> pageLogin(PageQuery pageQuery, String username, Boolean success);

    PageResult<OperLogRow> pageOper(PageQuery pageQuery, String username, String module);

    /**
     * 写一条操作日志。
     *
     * <p>由 {@code OperLogInterceptor} 在请求结束后调用。用独立事务（REQUIRES_NEW），
     * 业务事务回滚了这条日志也要留下 —— 失败的写操作正是最需要查的那种。
     */
    void record(OperLogEntry entry);

    record OperLogEntry(
            Long userId,
            String username,
            String module,
            String action,
            String method,
            String uri,
            String params,
            int costMs,
            boolean success,
            String ip
    ) {
    }
}
