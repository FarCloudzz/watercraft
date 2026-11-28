package com.watercraft.service;

import java.util.List;

/**
 * 角色管理。
 *
 * <p>角色 ↔ 菜单/权限点是一张纯关联表（{@code sys_role_menu}），
 * 权限判定走的是"角色下所有菜单的 access 码"，所以勾选菜单就等于授权。
 */
public interface RoleService {

    record RoleRow(Long id, String code, String name, Integer sort, Integer status, long userCount) {
    }

    record RoleCommand(String code, String name, Integer sort, Integer status, List<Long> menuIds) {
    }

    List<RoleRow> list();

    /** 该角色已勾选的菜单 id */
    List<Long> menuIds(Long roleId);

    Long create(RoleCommand command);

    void update(Long id, RoleCommand command);

    void delete(Long id);
}
