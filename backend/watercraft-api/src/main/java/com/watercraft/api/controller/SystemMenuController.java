package com.watercraft.api.controller;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.MenuService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 菜单管理（后台）。
 *
 * <p>权限码来自 {@code sys_menu.access}，由 {@code sys_role_menu} 授权；
 * 种子数据里 admin 拥有 {@code system:menu:create/update/delete}。
 */
@RestController
@RequestMapping("/system/menus")
public class SystemMenuController {

    private final MenuService menuService;

    public SystemMenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /** 分页平铺，供搜索 */
    @GetMapping
    public Result<PageResult<MenuService.MenuNode>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String path,
            @RequestParam(required = false) Integer type) {
        return Result.ok(menuService.page(pageQuery, new MenuService.MenuQuery(name, path, type)));
    }

    /** 全量树，供树形表格 */
    @GetMapping("/tree")
    public Result<List<MenuService.MenuNode>> tree() {
        return Result.ok(menuService.allTree());
    }

    @GetMapping("/{id}")
    public Result<MenuService.MenuNode> detail(@PathVariable Long id) {
        return Result.ok(menuService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:menu:create')")
    public Result<Long> create(@RequestBody MenuService.MenuCommand command) {
        return Result.ok(menuService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:menu:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody MenuService.MenuCommand command) {
        menuService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:menu:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        menuService.delete(id);
        return Result.ok();
    }
}
