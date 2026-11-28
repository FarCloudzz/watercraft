import http from '@/api/http'
import type { PageResult } from '@/types/api'

/** 后台系统管理：用户、角色、日志。 */

// ---------------------------------------------------------------- 用户

export interface UserRow {
  id: number
  username: string
  email: string | null
  nickname: string | null
  avatarUrl: string | null
  status: number
  lastLoginAt: string | null
  createdAt: string
  roleCodes: string[]
  roleIds: number[]
}

export interface UserPayload {
  username?: string
  email?: string | null
  nickname?: string | null
  avatarUrl?: string | null
  status?: number
  roleIds?: number[]
  /** 新建必填；更新时留空表示不改 */
  password?: string
}

export function getUsers(params: { pageNum?: number; pageSize?: number; keyword?: string; status?: number }) {
  return http.get<PageResult<UserRow>>('/system/users', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 10,
    ...(params.keyword ? { keyword: params.keyword } : {}),
    ...(params.status === undefined ? {} : { status: params.status }),
  })
}

export function createUser(payload: UserPayload) {
  return http.post<number>('/system/users', payload)
}

export function updateUser(id: number, payload: UserPayload) {
  return http.put<void>(`/system/users/${id}`, payload)
}

export function resetUserPassword(id: number, password: string) {
  return http.put<void>(`/system/users/${id}/password`, { password })
}

export function deleteUser(id: number) {
  return http.del<void>(`/system/users/${id}`)
}

// ---------------------------------------------------------------- 角色

export interface RoleRow {
  id: number
  code: string
  name: string
  sort: number
  status: number
  userCount: number
}

export interface RolePayload {
  code?: string
  name?: string
  sort?: number
  status?: number
  menuIds?: number[]
}

export function getRoles() {
  return http.get<RoleRow[]>('/system/roles')
}

export function getRoleMenuIds(id: number) {
  return http.get<number[]>(`/system/roles/${id}/menus`)
}

export function createRole(payload: RolePayload) {
  return http.post<number>('/system/roles', payload)
}

export function updateRole(id: number, payload: RolePayload) {
  return http.put<void>(`/system/roles/${id}`, payload)
}

export function deleteRole(id: number) {
  return http.del<void>(`/system/roles/${id}`)
}

// ---------------------------------------------------------------- 日志

export interface LoginLogRow {
  id: number
  userId: number | null
  username: string | null
  ip: string | null
  userAgent: string | null
  success: boolean
  message: string | null
  createdAt: string
}

export interface OperLogRow {
  id: number
  userId: number | null
  username: string | null
  module: string | null
  action: string | null
  method: string | null
  uri: string | null
  costMs: number | null
  success: boolean
  ip: string | null
  createdAt: string
}

export function getLoginLogs(params: { pageNum?: number; pageSize?: number; username?: string; success?: boolean }) {
  return http.get<PageResult<LoginLogRow>>('/system/logs/login', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 20,
    ...(params.username ? { username: params.username } : {}),
    ...(params.success === undefined ? {} : { success: params.success }),
  })
}

export function getOperLogs(params: { pageNum?: number; pageSize?: number; username?: string; module?: string }) {
  return http.get<PageResult<OperLogRow>>('/system/logs/oper', {
    pageNum: params.pageNum ?? 1,
    pageSize: params.pageSize ?? 20,
    ...(params.username ? { username: params.username } : {}),
    ...(params.module ? { module: params.module } : {}),
  })
}
