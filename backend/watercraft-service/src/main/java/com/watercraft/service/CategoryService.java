package com.watercraft.service;

import java.util.List;

/** 博客分类。 */
public interface CategoryService {

    /** 树形节点 */
    record CategoryNode(
            Long id,
            Long parentId,
            String name,
            String slug,
            String description,
            Integer sort,
            List<CategoryNode> children
    ) {
    }

    /** 新增 / 修改入参；slug 留空则由 name 自动生成 */
    record CategoryCommand(String name, String slug, String description, Long parentId, Integer sort) {
    }

    /** 树形结构（前台导航用） */
    List<CategoryNode> tree();

    /** 平铺列表（后台下拉、批量操作用） */
    List<CategoryNode> flat();

    CategoryNode detail(Long id);

    Long create(CategoryCommand command);

    void update(Long id, CategoryCommand command);

    void delete(Long id);
}
