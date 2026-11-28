package com.watercraft.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 数据库链路冒烟测试。
 *
 * <p>验证三件事：测试 profile 连到了独立库、Flyway 已把迁移跑完、种子数据在。
 * 这是后面所有 Service 集成测试的地基。
 *
 * <p>注意 {@code @ActiveProfiles({"local", "test"})}：
 * {@code local} 提供数据库密码（application-local.yml，不进版本库），
 * {@code test} 把 url 指向 watercraft_test 库。
 */
@SpringBootTest
@ActiveProfiles({"local", "test"})
class DatabaseSmokeTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("连的是 watercraft_test 库，不是开发库")
    void usesTestDatabase() {
        String database = jdbcTemplate.queryForObject("select current_database()", String.class);

        assertThat(database).isEqualTo("watercraft_test");
    }

    @Test
    @DisplayName("Flyway 迁移已执行到最新版本")
    void flywayMigrated() {
        Integer applied = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true", Integer.class);

        assertThat(applied).isNotNull().isGreaterThanOrEqualTo(5);
    }

    @Test
    @DisplayName("种子数据可见：概览菜单、示例文章")
    void seedDataVisible() {
        Integer dashboard = jdbcTemplate.queryForObject(
                "select count(*) from sys_menu where path = '/admin/dashboard' and is_deleted = 0",
                Integer.class);
        Integer articles = jdbcTemplate.queryForObject(
                "select count(*) from blog_article", Integer.class);

        assertThat(dashboard).isNotNull().isEqualTo(1);
        assertThat(articles).isNotNull().isEqualTo(1);
    }
}
