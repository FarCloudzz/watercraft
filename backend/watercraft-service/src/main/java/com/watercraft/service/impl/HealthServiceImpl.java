package com.watercraft.service.impl;

import com.watercraft.service.HealthService;
import com.watercraft.service.dto.HealthInfo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 健康检查实现：直接打三条最简单的 SQL，验证连接、时区、以及 Flyway 是否已建表。
 *
 * <p>失败时不抛异常，而是返回 {@code database = DOWN}，让探活接口本身永远可用。
 */
@Service
public class HealthServiceImpl implements HealthService {

    private static final String APP_NAME = "watercraft";

    private final JdbcTemplate jdbcTemplate;

    public HealthServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public HealthInfo check() {
        try {
            String version = jdbcTemplate.queryForObject("select version()", String.class);
            String now = jdbcTemplate.queryForObject(
                    "select to_char(now(), 'YYYY-MM-DD HH24:MI:SS TZ')", String.class);
            Integer tableCount = jdbcTemplate.queryForObject(
                    "select count(*) from information_schema.tables where table_schema = 'public' and table_type = 'BASE TABLE'",
                    Integer.class);

            return new HealthInfo(APP_NAME, "UP", "UP", version, now, tableCount, null);
        } catch (Exception e) {
            return new HealthInfo(APP_NAME, "DEGRADED", "DOWN", null, null, null, e.getMessage());
        }
    }
}
