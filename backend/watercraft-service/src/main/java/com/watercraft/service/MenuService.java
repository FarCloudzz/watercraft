package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.util.List;

/**
 * 菜单与权限点。
 */
public interface MenuService {

    /** 侧边栏节点（含子节点） */
    record MenuNode(
            Long id,
            Long parentId,
            String name,
            String comName,
            String path,
            String component,
            String icon,
            Integer type,
            String access,
            Integer isShow,
            Integer orderNum,
            List<MenuNode> children
    ) {
    }

    /** 列表查询条件 */
    record MenuQuery(String name, String path, Integer type) {
    }

    /** 新增 / 修改入参 */
    record MenuCommand(
            Long parentId,
            String name,
            String comName,
            String path,
            String component,
            String icon,
            Integer type,
            String access,
            Integer isShow,
            Integer orderNum
    ) {
    }

    /** 某个用户可见的侧边栏树 */
    List<MenuNode> asideTree(Long userId);

    /** 全量树（后台管理用，不做角色过滤） */
    List<MenuNode> allTree();

    /** 分页平铺（搜索结果用） */
    PageResult<MenuNode> page(PageQuery pageQuery, MenuQuery query);

    MenuNode detail(Long id);

    Long create(MenuCommand command);

    void update(Long id, MenuCommand command);

    void delete(Long id);
}
