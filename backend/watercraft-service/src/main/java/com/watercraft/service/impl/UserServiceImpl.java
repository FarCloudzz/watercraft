package com.watercraft.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.watercraft.common.exception.BizException;
import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.ErrorCode;
import com.watercraft.common.result.PageResult;
import com.watercraft.dao.entity.SysRole;
import com.watercraft.dao.entity.SysUser;
import com.watercraft.dao.mapper.SysRoleMapper;
import com.watercraft.dao.mapper.SysUserMapper;
import com.watercraft.service.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    /** 用户-角色、角色-菜单这类"纯关联表"直接用 JdbcTemplate，不值得为它们写实体 */
    private final JdbcTemplate jdbcTemplate;

    public UserServiceImpl(SysUserMapper userMapper,
                           SysRoleMapper roleMapper,
                           PasswordEncoder passwordEncoder,
                           JdbcTemplate jdbcTemplate) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public PageResult<UserRow> page(PageQuery pageQuery, String keyword, Integer status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, value)
                    .or().like(SysUser::getNickname, value)
                    .or().like(SysUser::getEmail, value));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByAsc(SysUser::getId);

        Page<SysUser> page = new Page<>(pageQuery.getPageNum(), pageQuery.getPageSize());
        IPage<SysUser> result = userMapper.selectPage(page, wrapper);

        // 一次把这一页用户的所有角色查出来，避免 N+1
        Map<Long, List<SysRole>> rolesByUser = rolesOf(result.getRecords().stream().map(SysUser::getId).toList());
        List<UserRow> list = new ArrayList<>(result.getRecords().size());
        for (SysUser user : result.getRecords()) {
            List<SysRole> roles = rolesByUser.getOrDefault(user.getId(), List.of());
            list.add(new UserRow(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getNickname(),
                    user.getAvatarUrl(),
                    user.getStatus(),
                    user.getLastLoginAt(),
                    user.getCreatedAt(),
                    roles.stream().map(SysRole::getCode).toList(),
                    roles.stream().map(SysRole::getId).toList()
            ));
        }
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public UserRow detail(Long id) {
        SysUser user = requireUser(id);
        List<SysRole> roles = rolesOf(List.of(id)).getOrDefault(id, List.of());
        return new UserRow(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                roles.stream().map(SysRole::getCode).toList(),
                roles.stream().map(SysRole::getId).toList()
        );
    }

    @Override
    @Transactional
    public Long create(UserCommand command) {
        if (!StringUtils.hasText(command.username())) {
            throw new BizException(400, "用户名不能为空");
        }
        if (!StringUtils.hasText(command.password()) || command.password().length() < 6) {
            throw new BizException(400, "密码至少 6 位");
        }

        SysUser user = new SysUser();
        user.setUsername(command.username().trim());
        user.setEmail(trimToNull(command.email()));
        user.setNickname(trimToNull(command.nickname()));
        user.setAvatarUrl(trimToNull(command.avatarUrl()));
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setStatus(normalizeStatus(command.status()));

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_USERNAME, "用户名或邮箱已被占用");
        }

        replaceRoles(user.getId(), command.roleIds());
        return user.getId();
    }

    @Override
    @Transactional
    public void update(Long id, UserCommand command) {
        SysUser existing = requireUser(id);

        SysUser patch = new SysUser();
        patch.setId(id);
        if (StringUtils.hasText(command.username())) {
            patch.setUsername(command.username().trim());
        }
        patch.setEmail(trimToNull(command.email()));
        patch.setNickname(trimToNull(command.nickname()));
        patch.setAvatarUrl(trimToNull(command.avatarUrl()));
        patch.setStatus(normalizeStatus(command.status()));
        // 密码为空表示不改；非空则一并更新
        if (StringUtils.hasText(command.password())) {
            if (command.password().length() < 6) {
                throw new BizException(400, "密码至少 6 位");
            }
            patch.setPasswordHash(passwordEncoder.encode(command.password()));
        }

        try {
            userMapper.updateById(patch);
        } catch (DuplicateKeyException e) {
            throw BizException.of(ErrorCode.DUPLICATE_USERNAME, "用户名或邮箱已被占用");
        }

        // 不许把自己踢出 admin 角色，避免把后台锁死
        if (command.roleIds() != null && id.equals(existing.getId())) {
            boolean stillAdmin = command.roleIds().stream().anyMatch(this::isAdminRole);
            if (!stillAdmin) {
                throw new BizException(400, "不能移除自己的管理员角色");
            }
        }
        if (command.roleIds() != null) {
            replaceRoles(id, command.roleIds());
        }
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String password) {
        requireUser(id);
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BizException(400, "密码至少 6 位");
        }
        SysUser patch = new SysUser();
        patch.setId(id);
        patch.setPasswordHash(passwordEncoder.encode(password));
        userMapper.updateById(patch);
    }

    @Override
    @Transactional
    public void delete(Long id, Long currentUserId) {
        requireUser(id);
        if (id.equals(currentUserId)) {
            throw new BizException(400, "不能删除自己");
        }
        // 至少留一个 admin，否则后台就没人能进了
        Long adminCount = jdbcTemplate.queryForObject("""
                select count(*)
                from sys_user u
                         join sys_user_role ur on ur.user_id = u.id
                         join sys_role r on r.id = ur.role_id
                where r.code = 'admin' and u.is_deleted = 0 and u.id <> ?
                """, Long.class, id);
        if (adminCount == null || adminCount == 0) {
            throw new BizException(400, "至少要保留一个管理员");
        }

        jdbcTemplate.update("delete from sys_user_role where user_id = ?", id);
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id)
                .set(SysUser::getIsDeleted, 1));
    }

    // ---------------------------------------------------------------- 内部

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.of(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private Map<Long, List<SysRole>> rolesOf(List<Long> userIds) {
        Map<Long, List<SysRole>> result = new HashMap<>();
        if (userIds.isEmpty()) {
            return result;
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(userIds.size(), "?"));
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("""
                select ur.user_id, r.id, r.code, r.name, r.sort, r.status
                from sys_user_role ur
                         join sys_role r on r.id = ur.role_id
                where ur.user_id in (%s) and r.is_deleted = 0
                order by r.sort
                """.formatted(placeholders), userIds.toArray());

        for (Map<String, Object> row : rows) {
            Long userId = ((Number) row.get("user_id")).longValue();
            SysRole role = new SysRole();
            role.setId(((Number) row.get("id")).longValue());
            role.setCode((String) row.get("code"));
            role.setName((String) row.get("name"));
            result.computeIfAbsent(userId, k -> new ArrayList<>()).add(role);
        }
        return result;
    }

    private void replaceRoles(Long userId, List<Long> roleIds) {
        jdbcTemplate.update("delete from sys_user_role where user_id = ?", userId);
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long roleId : roleIds) {
            jdbcTemplate.update("insert into sys_user_role (user_id, role_id) values (?, ?) "
                    + "on conflict do nothing", userId, roleId);
        }
    }

    private boolean isAdminRole(Long roleId) {
        SysRole role = roleMapper.selectById(roleId);
        return role != null && "admin".equals(role.getCode());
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

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
