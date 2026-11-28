/** 站点资料类型 */

/** 一段经历 */
export interface TimelineItem {
  period: string | null
  role: string | null
  org: string | null
  points: string[]
  tags: string[]
}

export interface SiteProfile {
  displayName: string
  headline: string | null
  avatarUrl: string | null
  bioMd: string
  /** 服务端渲染并消毒后的 bio */
  bioHtml: string
  resumeMd: string
  resumeHtml: string
  /** 键值对，如 github → 链接 */
  socials: Record<string, string>
  /** 经历（关于页的时间线） */
  timeline: TimelineItem[]
  /** 图集图片地址 */
  gallery: string[]
  updatedAt: string
}

export interface ProfilePayload {
  displayName: string
  headline?: string | null
  avatarUrl?: string | null
  bioMd: string
  resumeMd: string
  socials: Record<string, string>
  timeline: TimelineItem[]
  gallery: string[]
}
