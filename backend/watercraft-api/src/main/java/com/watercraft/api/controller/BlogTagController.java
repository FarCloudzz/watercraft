package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.TagService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 博客标签：读接口登录即可，写接口需要 {@code content:tag:manage}。 */
@RestController
@RequestMapping("/blog/tags")
public class BlogTagController {

    private final TagService tagService;

    public BlogTagController(TagService tagService) {
        this.tagService = tagService;
    }

    /** 标签云：带引用文章数，按数量倒序 */
    @GetMapping
    public Result<List<TagService.TagVo>> list() {
        return Result.ok(tagService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('content:tag:manage')")
    public Result<Long> create(@RequestBody TagService.TagCommand command) {
        return Result.ok(tagService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('content:tag:manage')")
    public Result<Void> update(@PathVariable Long id, @RequestBody TagService.TagCommand command) {
        tagService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('content:tag:manage')")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.ok();
    }
}
