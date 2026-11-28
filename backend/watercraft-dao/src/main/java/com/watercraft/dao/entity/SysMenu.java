package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 菜单与权限点。对应表 {@code sys_menu}。
 *
 * <p>type：0 目录 / 1 菜单 / 2 按钮。按钮不会出现在侧边栏，只贡献 {@code access} 权限码。
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    private String name;

    /** 前端 route.name */
    private String comName;

    private String path;

    /** 前端组件相对路径，如 admin/system/menu/index */
    private String component;

    private String icon;

    private Integer type;

    /** 权限码，如 system:menu:create */
    private String access;

    /** 1 显示 / 0 隐藏 */
    private Integer isShow;

    private Integer orderNum;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private Integer isDeleted;
}
