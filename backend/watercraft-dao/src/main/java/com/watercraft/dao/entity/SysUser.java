package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 用户。对应表 {@code sys_user}。
 *
 * <p>软删除由 MyBatis-Plus 的全局逻辑删除配置处理（{@code logic-delete-field: isDeleted}），
 * 所以这里的 {@code isDeleted} 不需要加 {@code @TableLogic}。
 */
@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String email;

    /** BCrypt 哈希，永不出现在接口响应里 */
    private String passwordHash;

    private String nickname;

    private String avatarUrl;

    /** 1 正常 / 0 禁用 */
    private Integer status;

    private OffsetDateTime lastLoginAt;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
