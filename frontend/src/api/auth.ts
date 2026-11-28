import http from '@/api/http'
import type { AuthUser, LoginResult } from '@/types/models'

export interface LoginPayload {
  email: string
  password: string
  remember?: boolean
}

/** 登录：成功后后端会 Set-Cookie，同时响应体里也带 token */
export function doLogin(payload: LoginPayload) {
  return http.post<LoginResult>('/auth/login', payload)
}

/** 当前用户 + 权限码。未登录时抛 BizError(401) */
export function getMe() {
  return http.get<AuthUser>('/auth/me')
}

/** 退出：后端清 Cookie */
export function doLogout() {
  return http.post<void>('/auth/logout')
}
