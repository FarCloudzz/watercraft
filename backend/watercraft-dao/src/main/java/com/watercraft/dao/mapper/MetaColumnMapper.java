package com.watercraft.dao.mapper;

import com.watercraft.dao.dto.MetaColumnRow;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 列元数据查询：直接读 PostgreSQL 系统目录，{@code COMMENT ON COLUMN} 就是中文标签。
 *
 * <p>表名走 {@code to_regclass(#{table})} 绑定，不拼 SQL；服务层还要再做一次白名单校验。
 */
public interface MetaColumnMapper {

    @Select("""
            select a.attname                                              as prop,
                   coalesce(col_description(a.attrelid, a.attnum), a.attname) as label,
                   a.attnum                                               as sort_order,
                   format_type(a.atttypid, a.atttypmod)                   as data_type
            from pg_attribute a
            where a.attrelid = to_regclass(#{table})
              and a.attnum > 0
              and not a.attisdropped
            order by a.attnum
            """)
    List<MetaColumnRow> selectColumns(@Param("table") String table);
}
