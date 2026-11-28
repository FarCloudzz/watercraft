import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type {
  WikiDetail,
  WikiPayload,
  WikiQueryParams,
  WikiRevision,
  WikiSummary,
} from '@/types/wiki'

/**
 * Wiki 词条接口。
 *
 * `GET /wiki/entries` 与 `GET /wiki/entries/{keyword}` 是匿名可读的，
 * 但访客只会拿到已发布词条——该限制在后端按登录态强制，不依赖前端。
 */

export function getWikiEntries(params: WikiQueryParams) {
  return http.get<PageResult<WikiSummary>>('/wiki/entries', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 20,
    ...(params.query ? { query: params.query } : {}),
    ...(params.category ? { category: params.category } : {}),
  })
}

export function getWikiEntry(keyword: string) {
  return http.get<WikiDetail>(`/wiki/entries/${encodeURIComponent(keyword)}`)
}

// ---------------------------------------------------------------- 后台写接口

export function getWikiEntryById(id: number) {
  return http.get<WikiDetail>(`/wiki/entries/id/${id}`)
}

export function createWikiEntry(payload: WikiPayload) {
  return http.post<number>('/wiki/entries', payload)
}

export function updateWikiEntry(id: number, payload: WikiPayload) {
  return http.put<void>(`/wiki/entries/${id}`, payload)
}

export function deleteWikiEntry(id: number) {
  return http.del<void>(`/wiki/entries/${id}`)
}

/** 历史版本列表（不含正文） */
export function getWikiRevisions(entryId: number) {
  return http.get<WikiRevision[]>(`/wiki/entries/${entryId}/revisions`)
}

/** 某一版的内容，用于「查看 / 恢复这一版」 */
export function getWikiRevision(revisionId: number) {
  return http.get<WikiDetail>(`/wiki/revisions/${revisionId}`)
}
