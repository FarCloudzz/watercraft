import axios, { type AxiosRequestConfig } from 'axios'
import type { Result } from '@/types/api'

/**
 * 业务异常。code 对应后端 ErrorCode：
 *   200 成功 · 400 参数 · 401 未登录 · 403 无权限 · 404 不存在 · 409 版本冲突 · 500 服务端
 *   -1 表示网络层错误（没拿到后端响应）
 */
export class BizError extends Error {
  readonly code: number

  constructor(code: number, message: string) {
    super(message)
    this.name = 'BizError'
    this.code = code
  }
}

const client = axios.create({
  // 与后端 server.servlet.context-path 保持一致；Vite 只做转发不做 rewrite
  baseURL: '/api',
  withCredentials: true,
  timeout: 15_000,
  headers: { 'Content-Type': 'application/json' },
})

client.interceptors.response.use(
  (response) => response,
  (error: any) => {
    const status: number | undefined = error?.response?.status
    const message: string =
      error?.response?.data?.message ?? error?.message ?? '网络异常，请稍后重试'

    // TODO(M1): status === 401 时清空 auth store，跳转 /admin/login?redirect=...
    return Promise.reject(new BizError(status ?? -1, message))
  },
)

/** 拆开 { code, message, data }，成功返回 data，失败抛 BizError */
function unwrap<T>(payload: Result<T>): T {
  if (payload && typeof payload === 'object' && 'code' in payload) {
    if (payload.code === 200) {
      return payload.data
    }
    throw new BizError(payload.code, payload.message)
  }
  // 非标准包装（如 Spring 默认错误页）原样返回，交给调用方判断
  return payload as unknown as T
}

async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await client.request<Result<T>>(config)
  return unwrap<T>(response.data)
}

export const http = {
  get: <T>(url: string, params?: Record<string, unknown>) =>
    request<T>({ url, method: 'get', params }),

  post: <T>(url: string, data?: unknown) => request<T>({ url, method: 'post', data }),

  put: <T>(url: string, data?: unknown) => request<T>({ url, method: 'put', data }),

  del: <T>(url: string, params?: Record<string, unknown>) =>
    request<T>({ url, method: 'delete', params }),

  /**
   * 上传（multipart）。
   *
   * 不能走 `post`：axios 默认那层会把 Content-Type 钉成 application/json，
   * 表单就发不出去。这里显式置为 undefined，让浏览器自己带上 boundary。
   * 上传比普通请求慢，超时单独放宽。
   */
  upload: <T>(url: string, form: FormData, onProgress?: (percent: number) => void) =>
    request<T>({
      url,
      method: 'post',
      data: form,
      headers: { 'Content-Type': undefined as unknown as string },
      timeout: 120_000,
      onUploadProgress: (event) => {
        if (onProgress && event.total) {
          onProgress(Math.round((event.loaded / event.total) * 100))
        }
      },
    }),
}

export default http
