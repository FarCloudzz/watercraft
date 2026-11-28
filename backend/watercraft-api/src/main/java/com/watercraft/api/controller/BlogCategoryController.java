package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.CategoryService;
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

/** 博客分类：读接口登录即可，写接口需要 {@code content:category:manage}。 */
@RestController
@RequestMapping("/blog/categories")
public class BlogCategoryController {

    private final CategoryService categoryService;

    public BlogCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /** 树形结构，前台导航用 */
    @GetMapping
    public Result<List<CategoryService.CategoryNode>> tree() {
        return Result.ok(categoryService.tree());
    }

    /** 平铺结构，后台下拉用 */
    @GetMapping("/flat")
    public Result<List<CategoryService.CategoryNode>> flat() {
        return Result.ok(categoryService.flat());
    }

    @GetMapping("/{id}")
    public Result<CategoryService.CategoryNode> detail(@PathVariable Long id) {
        return Result.ok(categoryService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('content:category:manage')")
    public Result<Long> create(@RequestBody CategoryService.CategoryCommand command) {
        return Result.ok(categoryService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('content:category:manage')")
    public Result<Void> update(@PathVariable Long id, @RequestBody CategoryService.CategoryCommand command) {
        categoryService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('content:category:manage')")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.ok();
    }
}
