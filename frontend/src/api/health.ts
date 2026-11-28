import http from '@/api/http'
import type { HealthInfo } from '@/types/api'

/** GET /api/health —— 探活，M0-3 用它验证「浏览器 → Vite 代理 → Spring Boot → PostgreSQL」整条链路 */
export function getHealth() {
  return http.get<HealthInfo>('/health')
}
