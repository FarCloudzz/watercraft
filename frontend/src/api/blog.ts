import http from '@/api/http'
import type { PageResult } from '@/types/api'
import type {
  ArticleDetail,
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
  })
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
