package com.watercraft.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.watercraft.dao.entity.SysFile;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SysFileMapper extends BaseMapper<SysFile> {

    /** 按内容哈希查已有文件，用于去重 */
    @Select("""
            select *
            from sys_file
            where sha256 = #{sha256}
            order by id
            limit 1
            """)
    SysFile selectBySha256(@Param("sha256") String sha256);
}
