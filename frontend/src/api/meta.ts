import http from '@/api/http'
import type { ColumnMeta } from '@/types/models'

/** 表头元数据：中文标签来自数据库 COMMENT */
export function getColumns(table: string) {
  return http.get<ColumnMeta[]>(`/meta/columns/${table}`)
}
