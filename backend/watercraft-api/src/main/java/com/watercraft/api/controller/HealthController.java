package com.watercraft.api.controller;

import com.watercraft.common.result.Result;
import com.watercraft.service.HealthService;
import com.watercraft.service.dto.HealthInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 探活接口：{@code GET /api/health}
 *
 * <p>不做鉴权，供本机调试、Nginx 健康检查、部署脚本使用。
 */
@RestController
@RequestMapping("/health")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public Result<HealthInfo> health() {
        return Result.ok(healthService.check());
    }
}
