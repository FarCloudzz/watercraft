import http from '@/api/http'
import type { DictItem } from '@/types/models'

/** 按类型取字典项，如 menuType / icon / articleStatus */
export function getDict(typeCode: string) {
  return http.get<DictItem[]>(`/dicts/${typeCode}`)
}
