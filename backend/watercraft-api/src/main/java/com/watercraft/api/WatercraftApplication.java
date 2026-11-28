package com.watercraft.api;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * watercraft 后端启动类。
 *
 * <p>注意 {@code scanBasePackages}：默认只会扫描 {@code com.watercraft.api}，
 * 而 Service 实现在 {@code com.watercraft.service}、Mapper 在 {@code com.watercraft.dao}。
 */
@SpringBootApplication(scanBasePackages = "com.watercraft")
@MapperScan("com.watercraft.dao.mapper")
public class WatercraftApplication {

    public static void main(String[] args) {
        SpringApplication.run(WatercraftApplication.class, args);
    }
}
