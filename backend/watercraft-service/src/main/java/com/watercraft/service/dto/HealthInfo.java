package com.watercraft.service.dto;

/**
 * 健康检查结果。
 *
 * <p>刻意用 record：不可变、无 Lombok、序列化稳定。
 *
 * @param application        应用名
 * @param status             总体状态：UP / DEGRADED
 * @param database           数据库状态：UP / DOWN
 * @param databaseVersion    PostgreSQL 版本串
 * @param databaseTime       数据库当前时间（顺带验证时区与连接）
 * @param publicTableCount   public schema 下的表数量（验证 Flyway 是否已建表）
 * @param message            异常说明；正常时为 null
 */
public record HealthInfo(
        String application,
        String status,
        String database,
        String databaseVersion,
        String databaseTime,
        Integer publicTableCount,
        String message
) {
}
