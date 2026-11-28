package com.watercraft.api.controller;

import com.watercraft.api.security.CurrentUserHolder;
import com.watercraft.common.result.Result;
import com.watercraft.service.MenuService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 框架级端点：前端启动时拿"我能看哪些菜单"。
 *
 * <p>因为附带权限过滤，必须登录后调用。
 */
@RestController
@RequestMapping("/menus")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    /** 侧边栏树（只含目录与菜单，已按 is_show 与角色过滤） */
    @GetMapping("/aside")
    public Result<List<MenuService.MenuNode>> aside() {
        Long userId = CurrentUserHolder.require().userId();
        return Result.ok(menuService.asideTree(userId));
    }

    /**
     * 动态路由树。M1 阶段返回结构与 aside 相同，
     * 前端用 {@code component} 字段拼 {@code () => import(`@/views/${component}.vue`)}。
     */
    @GetMapping("/routes")
    public Result<List<MenuService.MenuNode>> routes() {
        Long userId = CurrentUserHolder.require().userId();
        return Result.ok(menuService.asideTree(userId));
    }
}
