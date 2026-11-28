import http from '@/api/http'
import type { DictItem } from '@/types/models'

/** 按类型取字典项，如 menuType / icon / articleStatus */
export function getDict(typeCode: string) {
  return http.get<DictItem[]>(`/dicts/${typeCode}`)
}

// ---------------------------------------------------------------- 后台维护

export interface DictTypeRow {
  id: number
  typeCode: string
  typeName: string
  remark: string | null
  itemCount: number
}

export interface DictItemRow {
  id: number
  typeCode: string
  label: string
  value: string
  sort: number
  cssClass: string | null
}

export interface DictTypePayload {
  typeCode?: string
  typeName?: string
  remark?: string | null
}

export interface DictItemPayload {
  label?: string
  value?: string
  sort?: number
  cssClass?: string | null
}

export function getDictTypes() {
  return http.get<DictTypeRow[]>('/dicts/types')
}

export function createDictType(payload: DictTypePayload) {
  return http.post<number>('/dicts/types', payload)
}

export function updateDictType(id: number, payload: DictTypePayload) {
  return http.put<void>(`/dicts/types/${id}`, payload)
}

export function deleteDictType(id: number) {
  return http.del<void>(`/dicts/types/${id}`)
}

export function getDictItems(typeCode: string) {
  return http.get<DictItemRow[]>(`/dicts/${encodeURIComponent(typeCode)}/items`)
}

export function createDictItem(typeCode: string, payload: DictItemPayload) {
  return http.post<number>(`/dicts/${encodeURIComponent(typeCode)}/items`, payload)
}

export function updateDictItem(id: number, payload: DictItemPayload) {
  return http.put<void>(`/dicts/items/${id}`, payload)
}

export function deleteDictItem(id: number) {
  return http.del<void>(`/dicts/items/${id}`)
}
