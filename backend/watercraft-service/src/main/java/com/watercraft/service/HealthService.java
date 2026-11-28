package com.watercraft.service;

import com.watercraft.service.dto.HealthInfo;

/**
 * 健康检查。M0 阶段用来验证「Web 层 → 业务层 → 数据源」这条链路是否打通。
 */
public interface HealthService {

    HealthInfo check();
}
