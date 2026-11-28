import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type { LifeMomentDetail, LifeMomentPayload, LifeMomentSummary } from '@/types/life'

/** 生活记录。读接口匿名可访问，写接口需要 content:life:* 权限。 */

export function getLifeMoments(params: { pageNum?: number; pageSize?: number } = {}) {
  return http.get<PageResult<LifeMomentSummary>>('/life/moments', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 20,
  })
}

export function getLifeMoment(id: number) {
  return http.get<LifeMomentDetail>(`/life/moments/${id}`)
}

export function createLifeMoment(payload: LifeMomentPayload) {
  return http.post<number>('/life/moments', payload)
}

export function updateLifeMoment(id: number, payload: LifeMomentPayload) {
  return http.put<void>(`/life/moments/${id}`, payload)
}

export function deleteLifeMoment(id: number) {
  return http.del<void>(`/life/moments/${id}`)
}
