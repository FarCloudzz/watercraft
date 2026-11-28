package com.watercraft.service;

import com.watercraft.common.query.PageQuery;
import com.watercraft.common.result.PageResult;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 后台用户管理。
 *
 * <p>只做"管理"这一侧：登录与鉴权在 {@link AuthService}。
 * 密码永远以哈希保存，任何查询都不返回 {@code password_hash}。
 */
public interface UserService {

    record UserRow(
            Long id,
            String username,
            String email,
            String nickname,
            String avatarUrl,
            Integer status,
            OffsetDateTime lastLoginAt,
            OffsetDateTime createdAt,
            List<String> roleCodes,
            List<Long> roleIds
    ) {
    }

    /**
     * @param password 新建时必填；更新时为空表示不改密码
     */
    record UserCommand(
            String username,
            String email,
            String nickname,
            String avatarUrl,
            Integer status,
            List<Long> roleIds,
            String password
    ) {
    }

    PageResult<UserRow> page(PageQuery pageQuery, String keyword, Integer status);

    UserRow detail(Long id);

    Long create(UserCommand command);

    void update(Long id, UserCommand command);

    void resetPassword(Long id, String password);

    /** 不允许删除自己，也不允许删掉最后一个管理员 */
    void delete(Long id, Long currentUserId);
}
