/** 博客域类型，对应后端 ArticleService / CategoryService / TagService 的返回结构 */

export interface ArticleSummary {
  id: number
  title: string
  slug: string
  summary: string | null
  coverUrl: string | null
  categoryId: number | null
  /** 0 草稿 / 1 已发布 / 2 已归档 */
  status: number
  isTop: boolean
  viewCount: number
  publishedAt: string | null
  createdAt: string
  /** 原作者（仅从外部导入的内容才有） */
  sourceAuthor: string | null
}

export interface TagBrief {
  id: number
  name: string
  slug: string
}

export interface ArticleDetail extends ArticleSummary {
  contentMd: string
  /** 服务端渲染并消毒后的 HTML，可直接 v-html */
  contentHtml: string
  updatedAt: string
  version: number
  tags: TagBrief[]
  /** 原作者（仅从外部导入的内容才有） */
  sourceAuthor: string | null
  /** 原文链接（仅从外部导入的内容才有） */
  sourceUrl: string | null
}

export interface BlogCategory {
  id: number
  parentId: number
  name: string
  slug: string
  description: string | null
  sort: number
  children: BlogCategory[]
}

export interface BlogTag {
  id: number
  name: string
  slug: string
  articleCount: number
}

/** 列表查询参数 */
export interface ArticleQueryParams {
  pageNum?: number
  pageSize?: number
  categoryId?: number
  tagId?: number
  keyword?: string
  /** 按原作者筛选（导入的历史内容才有） */
  author?: string
  /** 只看原创（本站自己写的，source_author 为空） */
  original?: boolean
  /** 后台专用：不传则返回全部状态；访客会被后端强制成 1 */
  status?: number
}

/** 新建 / 更新文章的入参 */
export interface ArticlePayload {
  title: string
  slug?: string
  summary?: string | null
  coverUrl?: string | null
  contentMd: string
  categoryId?: number | null
  status?: number
  isTop?: boolean
  tagIds?: number[]
  /** 更新时必填（乐观锁） */
  version?: number
  /** 导入内容才有，手写文章传 null */
  sourceAuthor?: string | null
  sourceUrl?: string | null
  /** 本次修改说明，写进历史版本 */
  remark?: string | null
}

/** 目录页统计 */
export interface BlogStats {
  total: number
  /** 有发布日期的篇数（历史导入内容没有日期） */
  datedCount: number
  authors: { name: string; count: number }[]
  years: { year: number; count: number }[]
}

/** 阅读页底部的相邻文章 */
export interface ArticleNeighbor {
  id: number
  title: string
  slug: string
}

export interface ArticleNeighbors {
  prev: ArticleNeighbor | null
  next: ArticleNeighbor | null
  random: ArticleNeighbor | null
}
/** 文章历史版本（不含正文） */
export interface ArticleRevision {
  id: number
  articleId: number
  version: number
  title: string
  remark: string | null
  editorId: number | null
  createdAt: string
}

/** 文章历史版本的正文 */
export interface ArticleRevisionDetail {
  articleId: number
  version: number
  title: string
  summary: string | null
  contentMd: string
  contentHtml: string
  createdAt: string
}