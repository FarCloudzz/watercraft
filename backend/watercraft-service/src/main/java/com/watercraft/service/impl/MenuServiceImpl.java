package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.SysMenu;
import com.watercraft.dao.mapper.SysMenuMapper;
import com.watercraft.dao.mapper.SysRoleMenuMapper;
import com.watercraft.service.MenuService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MenuServiceImpl implements MenuService {

    private static final long ROOT_ID = 0L;

    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    public MenuServiceImpl(SysMenuMapper menuMapper, SysRoleMenuMapper roleMenuMapper) {
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
    }

    @Override
    public List<MenuNode> asideTree(Long userId) {
        return buildTree(menuMapper.selectAsideMenus(userId));
    }

    @Override
    public List<MenuNode> allTree() {
        List<SysMenu> rows = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getOrderNum)
                .orderByAsc(SysMenu::getId));
        return buildTree(rows);
    }

    @Override
    public PageResult<MenuNode> page(PageQuery pageQuery, MenuQuery query) {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        if (query != null) {
            if (StringUtils.hasText(query.name())) {
                wrapper.like(SysMenu::getName, query.name().trim());
            }
            if (StringUtils.hasText(query.path())) {
                wrapper.like(SysMenu::getPath, query.path().trim());
            }
            if (query.type() != null) {
                wrapper.eq(SysMenu::getType, query.type());
            }
        }
        wrapper.orderByAsc(SysMenu::getOrderNum).orderByAsc(SysMenu::getId);

        Page<SysMenu> page = menuMapper.selectPage(
                new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize()), wrapper);

        List<MenuNode> nodes = page.getRecords().stream()
                .map(row -> toNode(row, List.of()))
                .toList();
        return PageResult.of(nodes, page.getTotal());
    }

    @Override
    public MenuNode detail(Long id) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "菜单不存在");
        }
        return toNode(menu, List.of());
    }

    @Override
    @Transactional
    public Long create(MenuCommand command) {
        SysMenu menu = new SysMenu();
        apply(menu, command);
        menuMapper.insert(menu);
        return menu.getId();
    }

    @Override
    @Transactional
    public void update(Long id, MenuCommand command) {
        SysMenu existing = menuMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "菜单不存在");
        }
        if (Objects.equals(id, command.parentId())) {
            throw new BizException(400, "不能把自己设为自己的父菜单");
        }
        SysMenu patch = new SysMenu();
        patch.setId(id);
        apply(patch, command);
        menuMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysMenu existing = menuMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "菜单不存在");
        }
        Long childCount = menuMapper.selectCount(
                new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BizException(400, "该菜单下还有 " + childCount + " 个子菜单，请先删除子菜单");
        }
        // 没有物理外键，关联表要应用层手动清
        roleMenuMapper.deleteByMenuId(id);
        menuMapper.deleteById(id);
    }

    private void apply(SysMenu target, MenuCommand command) {
        if (command == null || !StringUtils.hasText(command.name())) {
            throw new BizException(400, "菜单名称不能为空");
        }

        long parentId = command.parentId() == null ? ROOT_ID : command.parentId();
        if (parentId != ROOT_ID) {
            SysMenu parent = menuMapper.selectById(parentId);
            if (parent == null) {
                throw new BizException(400, "父菜单不存在");
            }
            if (parent.getType() != null && parent.getType() == 2) {
                throw new BizException(400, "按钮类型不能作为父菜单");
            }
        }

        int type = command.type() == null ? 1 : command.type();
        if (type < 0 || type > 2) {
            throw new BizException(400, "菜单类型只能是 0 目录 / 1 菜单 / 2 按钮");
        }

        target.setParentId(parentId);
        target.setName(command.name().trim());
        target.setComName(trimToNull(command.comName()));
        target.setPath(command.path() == null ? "" : command.path().trim());
        target.setComponent(trimToNull(command.component()));
        target.setIcon(trimToNull(command.icon()));
        target.setType(type);
        target.setAccess(trimToNull(command.access()));
        target.setIsShow(command.isShow() == null ? 1 : command.isShow());
        target.setOrderNum(command.orderNum() == null ? 0 : command.orderNum());
    }

    private List<MenuNode> buildTree(List<SysMenu> rows) {
        Map<Long, List<SysMenu>> byParent = rows.stream()
                .collect(Collectors.groupingBy(
                        m -> m.getParentId() == null ? ROOT_ID : m.getParentId()));
        return buildChildren(ROOT_ID, byParent);
    }

    private List<MenuNode> buildChildren(Long parentId, Map<Long, List<SysMenu>> byParent) {
        List<SysMenu> children = byParent.get(parentId);
        if (children == null || children.isEmpty()) {
            return List.of();
        }
        List<MenuNode> nodes = new ArrayList<>(children.size());
        for (SysMenu child : children) {
            nodes.add(toNode(child, buildChildren(child.getId(), byParent)));
        }
        return nodes;
    }

    private static MenuNode toNode(SysMenu menu, List<MenuNode> children) {
        return new MenuNode(
                menu.getId(),
                menu.getParentId(),
                menu.getName(),
                menu.getComName(),
                menu.getPath(),
                menu.getComponent(),
                menu.getIcon(),
                menu.getType(),
                menu.getAccess(),
                menu.getIsShow(),
                menu.getOrderNum(),
                children
        );
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
