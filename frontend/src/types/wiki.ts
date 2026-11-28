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

/** 历史版本（不含正文） */
export interface WikiRevision {
  id: number
  entryId: number
  version: number
  remark: string | null
  editorId: number | null
  createdAt: string
}

/** 新建 / 更新词条的入参 */
export interface WikiPayload {
  /** 留空时后端从标题生成 */
  keyword?: string
  category?: WikiCategory
  title: string
  contentMd: string
  /** 提交说明，写进历史快照 */
  remark?: string | null
  status?: number
  /** 更新时必填（乐观锁） */
  version?: number
}
