package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.RoleService;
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

/** 角色管理。角色列表也用于用户编辑页的角色下拉，所以 list 只要求登录后再看权限点。 */
@RestController
@RequestMapping("/system/roles")
public class SystemRoleController {

    private final RoleService roleService;

    public SystemRoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('system:role:list') or hasAuthority('system:user:list')")
    public Result<List<RoleService.RoleRow>> list() {
        return Result.ok(roleService.list());
    }

    @GetMapping("/{id}/menus")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<Long>> menuIds(@PathVariable Long id) {
        return Result.ok(roleService.menuIds(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:role:create')")
    public Result<Long> create(@RequestBody RoleService.RoleCommand command) {
        return Result.ok(roleService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:role:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody RoleService.RoleCommand command) {
        roleService.update(id, command);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:role:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        roleService.delete(id);
        return Result.ok();
    }
}
