/** 站点资料类型 */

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
  updatedAt: string
}

export interface ProfilePayload {
  displayName: string
  headline?: string | null
  avatarUrl?: string | null
  bioMd: string
  resumeMd: string
  socials: Record<string, string>
}
