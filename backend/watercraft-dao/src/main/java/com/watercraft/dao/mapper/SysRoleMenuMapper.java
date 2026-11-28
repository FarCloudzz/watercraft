package com.watercraft.dao.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

/**
 * 角色-菜单关联。没有实体：只有两条"删关联"的场景需要它。
 */
public interface SysRoleMenuMapper {

    @Delete("delete from sys_role_menu where menu_id = #{menuId}")
    int deleteByMenuId(@Param("menuId") Long menuId);
}
