/** 与后端 service.dto 对应的视图模型 */

/** 菜单节点，对应 MenuService.MenuNode */
export interface MenuNode {
  id: number
  parentId: number
  name: string
  comName: string | null
  path: string
  component: string | null
  icon: string | null
  /** 0 目录 / 1 菜单 / 2 按钮 */
  type: number
  access: string | null
  /** 1 显示 / 0 隐藏 */
  isShow: number
  orderNum: number
  children: MenuNode[]
}

/** 当前登录用户，对应 AuthService.AuthUser */
export interface AuthUser {
  userId: number
  username: string
  nickname: string | null
  avatarUrl: string | null
  roles: string[]
  permissions: string[]
}

/** 登录结果，对应 AuthService.LoginResult */
export interface LoginResult {
  token: string
  tokenType: string
  expireAt: string
  userId: number
  username: string
  nickname: string | null
  avatarUrl: string | null
  roles: string[]
  permissions: string[]
}

/** 字典项，对应 DictService.DictItemVo */
export interface DictItem {
  label: string
  value: string
  sort: number
  cssClass: string | null
}

/** 列元数据，对应 MetaColumnService.ColumnMeta */
export interface ColumnMeta {
  prop: string
  label: string
  width: number
  sort: number
  hidden: boolean
  dataType: string
}

/** 新增 / 修改菜单的入参，对应 MenuService.MenuCommand */
export interface MenuCommand {
  parentId: number | null
  name: string
  comName: string | null
  path: string
  component: string | null
  icon: string | null
  type: number
  access: string | null
  isShow: number
  orderNum: number
}

/** 菜单节点去掉 children，用于编辑表单 */
export type MenuEditable = Omit<MenuNode, 'children'>

/**
 * 表格行：叶子的 children 用 undefined 而不是空数组。
 * Element Plus 的树形表格对 `children: []` 会画出展开箭头，所以要先归一化。
 */
export interface MenuRow extends MenuEditable {
  children?: MenuRow[]
}

