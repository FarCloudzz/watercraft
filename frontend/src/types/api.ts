/** 后端统一响应包装，对应 com.watercraft.common.result.Result */
export interface Result<T> {
  code: number
  message: string
  data: T
}

/** 分页结果，对应 com.watercraft.common.result.PageResult */
export interface PageResult<T> {
  list: T[]
  total: number
}

/** 探活信息，对应 com.watercraft.service.dto.HealthInfo */
export interface HealthInfo {
  application: string
  status: 'UP' | 'DEGRADED'
  database: 'UP' | 'DOWN'
  databaseVersion: string | null
  databaseTime: string | null
  publicTableCount: number | null
  message: string | null
}
