import http from '@/api/http'
import type { PageResult } from '@/types/api'

/**
 * 图片上传。
 *
 * 后端按内容 SHA-256 去重，并且**不看客户端声明的 MIME**（用文件头嗅探），
 * 所以这里不需要做类型校验 —— 传错了后端会明确告诉你实际是什么格式。
 */

export interface UploadedFile {
  id: number
  url: string
  originalName: string
  size: number
  mime: string
  sha256: string
  /** true 表示这张图之前就传过，url 指向已存在的文件 */
  deduped: boolean
}

export function uploadImage(file: File, onProgress?: (percent: number) => void) {
  const form = new FormData()
  form.append('file', file)
  return http.upload<UploadedFile>('/system/files', form, onProgress)
}

// ---------------------------------------------------------------- 后台文件列表

export interface StoredFile {
  id: number
  url: string
  originalName: string
  size: number
  mime: string
  uploaderId: number | null
  createdAt: string
}

export function getFiles(params: { pageNum?: number; pageSize?: number; keyword?: string } = {}) {
  return http.get<PageResult<StoredFile>>('/system/files', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 24,
    ...(params.keyword ? { keyword: params.keyword } : {}),
  })
}

export function deleteFile(id: number) {
  return http.del<void>(`/system/files/${id}`)
}