import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type {
  ArticleDetail,
  ArticleNeighbors,
  ArticleRevision,
  ArticleRevisionDetail,
  ArticlePayload,
  ArticleQueryParams,
  ArticleSummary,
  BlogCategory,
  BlogStats,
  BlogTag,
} from '@/types/blog'

/**
 * 博客前台接口。
 *
 * 这几个端点是**匿名可访问**的（见后端 SecurityConfig 的 PUBLIC_GET），
 * 但访客拿到的永远只有已发布文章 —— 该限制在后端按登录态强制，不依赖前端。
 */

export function getArticles(params: ArticleQueryParams) {
  return http.get<PageResult<ArticleSummary>>('/blog/articles', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 10,
    ...(params.categoryId ? { categoryId: params.categoryId } : {}),
    ...(params.tagId ? { tagId: params.tagId } : {}),
    ...(params.keyword ? { keyword: params.keyword } : {}),
    ...(params.author ? { author: params.author } : {}),
    ...(params.original ? { original: true } : {}),
    ...(params.status !== undefined && params.status !== null ? { status: params.status } : {}),
  })
}

/** 后台：按 id 取详情（含 contentMd 与 version） */
export function getArticleById(id: number) {
  return http.get<ArticleDetail>(`/blog/articles/id/${id}`)
}

export function createArticle(body: ArticlePayload) {
  return http.post<number>('/blog/articles', body)
}

export function updateArticle(id: number, body: ArticlePayload) {
  return http.put<void>(`/blog/articles/${id}`, body)
}

export function publishArticle(id: number) {
  return http.put<void>(`/blog/articles/${id}/publish`)
}

export function deleteArticle(id: number) {
  return http.del<void>(`/blog/articles/${id}`)
}

/** 文章历史版本列表（不含正文） */
export function getArticleRevisions(articleId: number) {
  return http.get<ArticleRevision[]>(`/blog/articles/${articleId}/revisions`)
}

/** 某一版的内容 */
export function getArticleRevision(revisionId: number) {
  return http.get<ArticleRevisionDetail>(`/blog/articles/revisions/${revisionId}`)
}

/** 上一篇 / 下一篇 / 随机一篇（匿名可读，只返回已发布） */
export function getArticleNeighbors(slug: string) {
  return http.get<ArticleNeighbors>(`/blog/articles/slug/${encodeURIComponent(slug)}/neighbors`)
}

/** 编辑器实时预览：服务端渲染同一套规则，保证所见即所得 */
export function previewMarkdown(contentMd: string) {
  return http.post<string>('/blog/articles/preview', { contentMd })
}

/** 目录页统计：总数 / 作者分布 / 年份分布 */
export function getBlogStats() {
  return http.get<BlogStats>('/blog/articles/stats')
}

export function getArticleBySlug(slug: string) {
  return http.get<ArticleDetail>(`/blog/articles/slug/${encodeURIComponent(slug)}`)
}

/** 分类树 */
export function getCategories() {
  return http.get<BlogCategory[]>('/blog/categories')
}

/** 分类平铺（筛选用） */
export function getCategoriesFlat() {
  return http.get<BlogCategory[]>('/blog/categories/flat')
}

/** 标签云（带文章数） */
export function getTags() {
  return http.get<BlogTag[]>('/blog/tags')
}
