package com.watercraft.dao.dto;

import lombok.Data;

/**
 * PostgreSQL 目录里的列信息（一条 {@code pg_attribute} 记录）。
 *
 * <p>用普通 POJO 而不是 record：MyBatis 对 record 的构造器映射需要额外配置，
 * 这里用 setter 映射更稳。
 */
@Data
public class MetaColumnRow {

    /** 列名，如 create_time */
    private String prop;

    /** 中文标签，取自 COMMENT；没写注释时回落为列名 */
    private String label;

    /** 列序号（从 1 开始） */
    private Integer sortOrder;

    /** 数据库类型，如 varchar(64) */
    private String dataType;
}
