/** 生活记录类型 */

export interface LifeMomentSummary {
  id: number
  title: string | null
  mood: string | null
  location: string | null
  /** 第一张图，当封面用；没有图就是 null */
  coverUrl: string | null
  imageCount: number
  takenAt: string | null
  createdAt: string
}

export interface LifeMomentDetail {
  id: number
  title: string | null
  contentMd: string
  images: string[]
  mood: string | null
  location: string | null
  takenAt: string | null
  createdAt: string
  updatedAt: string
}

export interface LifeMomentPayload {
  title?: string | null
  contentMd: string
  images: string[]
  mood?: string | null
  location?: string | null
  takenAt?: string | null
}
