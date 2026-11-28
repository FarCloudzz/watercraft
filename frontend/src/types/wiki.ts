/** Wiki 域类型 */

export interface WikiSummary {
  id: number
  keyword: string
  title: string
  status: number
  version: number
  excerpt: string | null
  updatedAt: string
}

export interface WikiDetail {
  id: number
  keyword: string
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
}
