package com.watercraft.api.controller;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.LifeService;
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
 * 生活记录接口。
 *
 * <p>读接口匿名可访问（前台「生活」页用），写接口需要 {@code content:life:*}。
 * 这张表没有状态字段，所以不存在"草稿对访客隐藏"的问题。
 */
@RestController
@RequestMapping("/life")
public class LifeController {

    private final LifeService lifeService;

    public LifeController(LifeService lifeService) {
        this.lifeService = lifeService;
    }

    @GetMapping("/moments")
    public Result<PageResult<LifeService.MomentSummary>> page(PageQuery pageQuery) {
        return Result.ok(lifeService.page(pageQuery));
    }

    @GetMapping("/moments/{id}")
    public Result<LifeService.MomentDetail> detail(@PathVariable Long id) {
        return Result.ok(lifeService.detail(id));
    }

    @PostMapping("/moments")
    @PreAuthorize("hasAuthority('content:life:create')")
    public Result<Long> create(@RequestBody LifeService.MomentCommand command) {
        return Result.ok(lifeService.create(command));
    }

    @PutMapping("/moments/{id}")
    @PreAuthorize("hasAuthority('content:life:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody LifeService.MomentCommand command) {
        lifeService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/moments/{id}")
    @PreAuthorize("hasAuthority('content:life:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        lifeService.delete(id);
        return Result.ok();
    }
}
