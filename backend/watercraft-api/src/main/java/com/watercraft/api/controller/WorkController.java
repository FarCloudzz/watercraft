package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.WorkService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 作品接口。
 *
 * <p>访客只能看到 {@code status=1} 的作品（Controller 按登录态强制），
 * 隐藏的作品只有登录后才可见。
 */
@RestController
@RequestMapping("/works")
public class WorkController {

    private final WorkService workService;

    public WorkController(WorkService workService) {
        this.workService = workService;
    }

    @GetMapping
    public Result<PageResult<WorkService.WorkSummary>> page(PageQuery pageQuery) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(workService.page(pageQuery, anonymous));
    }

    @GetMapping("/{id}")
    public Result<WorkService.WorkDetail> detail(@PathVariable Long id) {
        boolean anonymous = CurrentUserHolder.nullable() == null;
        return Result.ok(workService.detail(id, anonymous));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('content:work:create')")
    public Result<Long> create(@RequestBody WorkService.WorkCommand command) {
        return Result.ok(workService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('content:work:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody WorkService.WorkCommand command) {
        workService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('content:work:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        workService.delete(id);
        return Result.ok();
    }
}
