package com.watercraft.api.controller;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.LogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 日志查询（只读）。两个页签分别查登录日志与操作日志。 */
@RestController
@RequestMapping("/system/logs")
public class SystemLogController {

    private final LogService logService;

    public SystemLogController(LogService logService) {
        this.logService = logService;
    }

    @GetMapping("/login")
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<PageResult<LogService.LoginLogRow>> loginLogs(
            PageQuery pageQuery,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Boolean success) {
        return Result.ok(logService.pageLogin(pageQuery, username, success));
    }

    @GetMapping("/oper")
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<PageResult<LogService.OperLogRow>> operLogs(
            PageQuery pageQuery,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String module) {
        return Result.ok(logService.pageOper(pageQuery, username, module));
    }
}
