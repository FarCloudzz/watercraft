package com.watercraft.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * watercraft 后端启动类。
 *
 * <p>注意 {@code scanBasePackages}：默认只会扫描 {@code com.watercraft.api}，
 * 而 Service 实现在 {@code com.watercraft.service}、Mapper 在 {@code com.watercraft.dao}。
 *
 * <p>排除 {@link UserDetailsServiceAutoConfiguration}：认证由 JWT 过滤器 + 自己查库完成，
 * 不排出的话启动日志会打印一个随机生成的默认密码，徒增困惑。
 */
@SpringBootApplication(
        scanBasePackages = "com.watercraft",
        exclude = UserDetailsServiceAutoConfiguration.class
)
@MapperScan("com.watercraft.dao.mapper")
public class WatercraftApplication {

    public static void main(String[] args) {
        SpringApplication.run(WatercraftApplication.class, args);
    }
}
