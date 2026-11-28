package com.watercraft.api.config;

import com.watercraft.service.storage.StorageProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 把上传目录映射成静态资源。
 *
 * <p>配置里的 {@code url-prefix} 是「前端看到的地址」，含 context-path（/api）；
 * 但 Spring MVC 的 resource handler 匹配的是**去掉 context-path 之后**的路径，
 * 所以这里要把前缀自动裁掉，避免同一件事要配两遍还容易配错。
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final StorageProperties storage;
    private final String contextPath;

    public WebMvcConfig(StorageProperties storage,
                        @Value("${server.servlet.context-path:}") String contextPath) {
        this.storage = storage;
        this.contextPath = contextPath;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String pattern = storage.getUrlPrefix();
        if (StringUtils.hasText(contextPath) && pattern.startsWith(contextPath)) {
            pattern = pattern.substring(contextPath.length());
        }
        if (!pattern.startsWith("/")) {
            pattern = "/" + pattern;
        }
        if (pattern.endsWith("/")) {
            pattern = pattern.substring(0, pattern.length() - 1);
        }

        Path root = Paths.get(storage.getRoot()).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }

        registry.addResourceHandler(pattern + "/**")
                .addResourceLocations(location);
    }
}
