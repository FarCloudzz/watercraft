package com.watercraft.service;

import java.util.List;

/**
 * 列元数据：读 PostgreSQL 系统目录 + {@code sys_table_column} 覆盖。
 * 前端表格页用它渲染表头，不用手写列定义。
 */
public interface MetaColumnService {

    record ColumnMeta(
            String prop,
            String label,
            Integer width,
            Integer sort,
            boolean hidden,
            String dataType
    ) {
    }

    List<ColumnMeta> columnsOf(String table);
}
