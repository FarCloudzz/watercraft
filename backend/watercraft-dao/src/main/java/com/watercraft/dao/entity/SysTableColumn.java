package com.watercraft.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.OffsetDateTime;

/** 列元数据覆盖。对应表 {@code sys_table_column}（无软删除）。 */
@Data
@TableName("sys_table_column")
public class SysTableColumn {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String tableName;

    private String columnName;

    private String label;

    private Integer width;

    private Integer sort;

    private Boolean isHidden;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;
}
