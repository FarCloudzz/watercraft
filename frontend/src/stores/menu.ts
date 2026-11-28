import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getMenuRoutes } from '@/api/menu'
import type { MenuNode } from '@/types/models'

/**
 * 动态菜单。
 *
 * 只负责"数据 + 状态"，路由的增删由 {@code router/guard.ts} 调用
 * {@code router/dynamic.ts} 完成 —— 这样 store 不依赖 router 实例，避免循环引用。
 */
export const useMenuStore = defineStore('menu', () => {
  /** 侧边栏树（已按角色过滤） */
  const tree = ref<MenuNode[]>([])
  /** 动态路由是否已注册 */
  const routesReady = ref(false)
  /** 已注册的路由名，退出登录时用来移除 */
  const registeredNames = ref<string[]>([])

  /** id → 节点，方便按 id 找标题、图标 */
  const byId = computed(() => {
    const map = new Map<number, MenuNode>()
    const walk = (nodes: MenuNode[]) => {
      for (const node of nodes) {
        map.set(node.id, node)
        if (node.children?.length) walk(node.children)
      }
    }
    walk(tree.value)
    return map
  })

  /** 前端路由树里"可点击的叶子菜单"（type === 1 且有 component） */
  const leafMenus = computed(() => {
    const result: MenuNode[] = []
    const walk = (nodes: MenuNode[]) => {
      for (const node of nodes) {
        if (node.type === 1 && node.component) result.push(node)
        if (node.children?.length) walk(node.children)
      }
    }
    walk(tree.value)
    return result
  })

  async function fetchTree() {
    tree.value = await getMenuRoutes()
    return tree.value
  }

  function markReady(names: string[]) {
    registeredNames.value = names
    routesReady.value = true
  }

  /** 清空菜单状态，返回需要从 router 移除的路由名 */
  function reset(): string[] {
    const names = registeredNames.value
    tree.value = []
    registeredNames.value = []
    routesReady.value = false
    return names
  }

  return { tree, routesReady, byId, leafMenus, fetchTree, markReady, reset }
})
