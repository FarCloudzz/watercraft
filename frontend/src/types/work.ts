/** 作品类型 */

export interface WorkSummary {
  id: number
  title: string
  summary: string | null
  coverUrl: string | null
  tech: string[]
  repoUrl: string | null
  demoUrl: string | null
  sort: number
  status: number
  updatedAt: string
}

export interface WorkDetail {
  id: number
  title: string
  summary: string | null
  coverUrl: string | null
  contentMd: string
  /** 服务端渲染并消毒后的 HTML */
  contentHtml: string
  tech: string[]
  repoUrl: string | null
  demoUrl: string | null
  sort: number
  status: number
  createdAt: string
  updatedAt: string
}

export interface WorkPayload {
  title: string
  summary?: string | null
  coverUrl?: string | null
  contentMd: string
  tech: string[]
  repoUrl?: string | null
  demoUrl?: string | null
  sort?: number
  status?: number
}
