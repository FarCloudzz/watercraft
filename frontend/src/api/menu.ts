import http from '@/api/http'
import type { MenuCommand, MenuNode } from '@/types/models'
import type { PageResult } from '@/types/api'

/** 当前用户可见的动态路由树（登录后调用） */
export function getMenuRoutes() {
  return http.get<MenuNode[]>('/menus/routes')
}

/** 后台管理：全量菜单树 */
export function getMenuTree() {
  return http.get<MenuNode[]>('/system/menus/tree')
}

/** 后台管理：分页平铺（搜索用） */
export function getMenuPage(params: Record<string, unknown>) {
  return http.get<PageResult<MenuNode>>('/system/menus', params)
}

export function createMenu(body: MenuCommand) {
  return http.post<number>('/system/menus', body)
}

export function updateMenu(id: number, body: MenuCommand) {
  return http.put<void>(`/system/menus/${id}`, body)
}

export function deleteMenu(id: number) {
  return http.del<void>(`/system/menus/${id}`)
}
