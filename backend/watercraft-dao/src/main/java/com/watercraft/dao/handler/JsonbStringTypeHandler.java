package com.watercraft.dao.handler;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * 让 Java 的 {@code String} 直接读写 PostgreSQL 的 {@code jsonb} 列。
 *
 * <p>关键在 {@code setObject(i, value, Types.OTHER)}：让驱动以「未指定类型」发送，
 * 由 PostgreSQL 自己往 {@code jsonb} 上转。直接 {@code setString} 会报
 * {@code column is of type jsonb but expression is of type character varying}
 * （除非把 JDBC URL 加 {@code stringtype=unspecified}，那是全局行为，不想动）。
 *
 * <p>用它的实体需要 {@code @TableName(autoResultMap = true)} 才会生效。
 */
@MappedTypes(String.class)
public class JsonbStringTypeHandler extends BaseTypeHandler<String> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setObject(i, parameter, Types.OTHER);
    }

    @Override
    public String getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return rs.getString(columnName);
    }

    @Override
    public String getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return rs.getString(columnIndex);
    }

    @Override
    public String getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return cs.getString(columnIndex);
    }
}
