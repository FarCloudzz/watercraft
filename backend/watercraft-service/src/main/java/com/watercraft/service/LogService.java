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
}
