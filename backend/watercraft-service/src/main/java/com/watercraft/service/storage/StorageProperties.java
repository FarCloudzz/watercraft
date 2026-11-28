package com.watercraft.service.storage;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 本地文件存储配置。
 *
 * <pre>
 * watercraft:
 *   storage:
 *     root: ./uploads
 *     url-prefix: /api/uploads
 *     max-size-bytes: 10485760
 * </pre>
 */
@Data
@Component
@ConfigurationProperties(prefix = "watercraft.storage")
public class StorageProperties {

    /** 磁盘根目录，相对启动时的工作目录 */
    private String root = "./uploads";

    /**
     * 对外 URL 前缀。
     *
     * <p>注意要**带上 context-path**（本项目是 /api），因为前端拿到的就是这个地址。
     * 静态资源映射的 servlet 路径由 WebMvcConfig 自动去掉 context-path 得到。
     */
    private String urlPrefix = "/api/uploads";

    /** 单文件大小上限 */
    private long maxSizeBytes = 10L * 1024 * 1024;

    /** 允许的扩展名（不放行 svg：SVG 可内嵌脚本，同源加载会变成 XSS） */
    private Set<String> allowedExtensions = Set.of("png", "jpg", "jpeg", "webp", "gif", "avif");
}
