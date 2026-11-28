import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type { WorkDetail, WorkPayload, WorkSummary } from '@/types/work'

/** 作品。访客只能看到状态为「展示」的，隐藏项只有登录后可见。 */

export function getWorks(params: { pageNum?: number; pageSize?: number } = {}) {
  return http.get<PageResult<WorkSummary>>('/works', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 20,
  })
}

export function getWork(id: number) {
  return http.get<WorkDetail>(`/works/${id}`)
}

export function createWork(payload: WorkPayload) {
  return http.post<number>('/works', payload)
}

export function updateWork(id: number, payload: WorkPayload) {
  return http.put<void>(`/works/${id}`, payload)
}

export function deleteWork(id: number) {
  return http.del<void>(`/works/${id}`)
}
