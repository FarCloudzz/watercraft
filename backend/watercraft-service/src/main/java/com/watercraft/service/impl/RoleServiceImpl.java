package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.dao.entity.SysRole;
import com.watercraft.dao.mapper.SysRoleMapper;
import com.watercraft.service.RoleService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Service
public class RoleServiceImpl implements RoleService {

    private final SysRoleMapper roleMapper;
    private final JdbcTemplate jdbcTemplate;

    public RoleServiceImpl(SysRoleMapper roleMapper, JdbcTemplate jdbcTemplate) {
        this.roleMapper = roleMapper;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<RoleRow> list() {
        List<SysRole> roles = roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSort).orderByAsc(SysRole::getId));
        List<RoleRow> rows = new ArrayList<>(roles.size());
        for (SysRole role : roles) {
            Long count = jdbcTemplate.queryForObject(
                    "select count(*) from sys_user_role ur join sys_user u on u.id = ur.user_id "
                            + "where ur.role_id = ? and u.is_deleted = 0",
                    Long.class, role.getId());
            rows.add(new RoleRow(role.getId(), role.getCode(), role.getName(), role.getSort(),
                    role.getStatus(), count == null ? 0 : count));
        }
        return rows;
    }

    @Override
    public List<Long> menuIds(Long roleId) {
        return jdbcTemplate.queryForList(
                "select menu_id from sys_role_menu where role_id = ? order by menu_id",
                Long.class, roleId);
    }

    @Override
    @Transactional
    public Long create(RoleCommand command) {
        if (!StringUtils.hasText(command.code()) || !StringUtils.hasText(command.name())) {
            throw new BizException(400, "角色编码与名称都不能为空");
        }
        SysRole entity = new SysRole();
        entity.setCode(command.code().trim());
        entity.setName(command.name().trim());
        entity.setSort(command.sort() == null ? 0 : command.sort());
        entity.setStatus(normalizeStatus(command.status()));
        try {
            roleMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BizException(409, "角色编码已存在：" + entity.getCode());
        }
        replaceMenus(entity.getId(), command.menuIds());
        return entity.getId();
    }

    @Override
    @Transactional
    public void update(Long id, RoleCommand command) {
        SysRole existing = roleMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "角色不存在");
        }
        SysRole patch = new SysRole();
        patch.setId(id);
        if (StringUtils.hasText(command.name())) {
            patch.setName(command.name().trim());
        }
        patch.setSort(command.sort() == null ? existing.getSort() : command.sort());
        patch.setStatus(normalizeStatus(command.status()));
        roleMapper.updateById(patch);

        if (command.menuIds() != null) {
            replaceMenus(id, command.menuIds());
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysRole existing = roleMapper.selectById(id);
        if (existing == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "角色不存在");
        }
        if ("admin".equals(existing.getCode())) {
            throw new BizException(400, "不能删除 admin 角色");
        }
        Long userCount = jdbcTemplate.queryForObject(
                "select count(*) from sys_user_role ur join sys_user u on u.id = ur.user_id "
                        + "where ur.role_id = ? and u.is_deleted = 0",
                Long.class, id);
        if (userCount != null && userCount > 0) {
            throw new BizException(400, "仍有 " + userCount + " 个用户在使用这个角色，请先改掉他们的角色");
        }

        jdbcTemplate.update("delete from sys_role_menu where role_id = ?", id);
        roleMapper.update(null, new LambdaUpdateWrapper<SysRole>()
                .eq(SysRole::getId, id)
                .set(SysRole::getIsDeleted, 1));
    }

    // ---------------------------------------------------------------- 内部

    private void replaceMenus(Long roleId, List<Long> menuIds) {
        jdbcTemplate.update("delete from sys_role_menu where role_id = ?", roleId);
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        for (Long menuId : menuIds) {
            jdbcTemplate.update("insert into sys_role_menu (role_id, menu_id) values (?, ?)", roleId, menuId);
        }
    }

    private int normalizeStatus(Integer status) {
        if (status == null) {
            return 1;
        }
        if (status != 0 && status != 1) {
            throw new BizException(400, "状态只能是 0 停用 / 1 启用");
        }
        return status;
    }
}
