package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;
import com.watercraft.common.result.Result;
import com.watercraft.service.UserService;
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

/**
 * 后台用户管理。
 *
 * <p>列表需要 {@code system:user:list}；增删改各自对应权限点。
 * 删除时把当前登录用户传下去，Service 用它挡住"删自己"。
 */
@RestController
@RequestMapping("/system/users")
public class SystemUserController {

    private final UserService userService;

    public SystemUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<PageResult<UserService.UserRow>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.ok(userService.page(pageQuery, keyword, status));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<UserService.UserRow> detail(@PathVariable Long id) {
        return Result.ok(userService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:user:create')")
    public Result<Long> create(@RequestBody UserService.UserCommand command) {
        return Result.ok(userService.create(command));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:update')")
    public Result<Void> update(@PathVariable Long id, @RequestBody UserService.UserCommand command) {
        userService.update(id, command);
        return Result.ok();
    }

    /** 重置密码单独一个入口，避免和"编辑资料"混在一起误操作 */
    @PutMapping("/{id}/password")
    @PreAuthorize("hasAuthority('system:user:update')")
    public Result<Void> resetPassword(@PathVariable Long id,
                                      @RequestBody java.util.Map<String, String> body) {
        userService.resetPassword(id, body.get("password"));
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id, CurrentUserHolder.require().userId());
        return Result.ok();
    }
}
