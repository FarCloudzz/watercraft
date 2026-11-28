package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 用户的权限码集合（来自 type=2 按钮与带 access 的菜单）。
     *
     * <p>注意：这里不能依赖 MyBatis-Plus 的全局逻辑删除（自定义 SQL 不会自动拼条件），
     * 所以手写 {@code m.is_deleted = 0}。
     */
    @Select("""
            select distinct m.access
            from sys_menu m
            join sys_role_menu rm on rm.menu_id = m.id
            join sys_user_role ur on ur.role_id = rm.role_id
            where ur.user_id = #{userId}
              and m.access is not null
              and m.access <> ''
              and m.is_deleted = 0
            """)
    List<String> selectPermissions(@Param("userId") Long userId);

    /** 侧边栏菜单：只要目录(0)与菜单(1)，且 is_show = 1 */
    @Select("""
            select distinct m.*
            from sys_menu m
            join sys_role_menu rm on rm.menu_id = m.id
            join sys_user_role ur on ur.role_id = rm.role_id
            where ur.user_id = #{userId}
              and m.is_deleted = 0
              and m.type in (0, 1)
              and m.is_show = 1
            order by m.order_num, m.id
            """)
    List<SysMenu> selectAsideMenus(@Param("userId") Long userId);
}
