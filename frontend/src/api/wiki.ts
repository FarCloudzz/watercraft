import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type { WikiDetail, WikiQueryParams, WikiSummary } from '@/types/wiki'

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
