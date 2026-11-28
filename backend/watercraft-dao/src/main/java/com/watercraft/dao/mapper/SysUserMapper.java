package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 用户拥有的角色编码，如 ["admin"] */
    @Select("""
            select distinct r.code
            from sys_role r
            join sys_user_role ur on ur.role_id = r.id
            where ur.user_id = #{userId}
              and r.status = 1
              and r.is_deleted = 0
            """)
    List<String> selectRoleCodes(@Param("userId") Long userId);
}
