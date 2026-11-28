/** Wiki 域类型 */

/**
 * 词条分类。值是写进库里的字符串，和路由 meta.category 一致。
 *
 * - `caritas`：Caritas 词条
 * - `period`：周期词条
 */
export type WikiCategory = 'caritas' | 'period'

export interface WikiSummary {
  id: number
  keyword: string
  category: WikiCategory
  title: string
  status: number
  version: number
  excerpt: string | null
  updatedAt: string
}

export interface WikiDetail {
  id: number
  keyword: string
  category: WikiCategory
  title: string
  contentMd: string
  /** 服务端渲染并消毒后的 HTML，可直接 v-html */
  contentHtml: string
  authorId: number | null
  status: number
  version: number
  createdAt: string
  updatedAt: string
}

export interface WikiQueryParams {
  pageNum?: number
  pageSize?: number
  query?: string
  /** 分类过滤 */
  category?: WikiCategory
}
