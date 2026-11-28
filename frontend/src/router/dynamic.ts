import type { RouteRecordRaw, Router } from 'vue-router'
import type { MenuNode } from '@/types/models'

/**
 * 动态路由：把后端菜单树转成路由，挂到 AdminLayout 之下。
 *
 * 用 `import.meta.glob` 而不是 `import('@/views/' + x)`：
 *   - glob 是静态可分析的，Vite 不会警告、也能正确分包
 *   - 组件名写错时能明确 `console.warn`，而不是运行时白屏
 */
const viewModules = import.meta.glob('/src/views/**/*.vue')

/** 后端菜单 path 是最终 URL（如 /admin/system/menu），嵌套路由需要相对路径 */
function toChildPath(path: string): string {
  return path.replace(/^\/admin\/?/, '').replace(/^\//, '')
}

function resolveComponent(component: string) {
  const key = `/src/views/${component}.vue`
  const loader = viewModules[key]
  if (!loader) {
    console.warn(`[router] 菜单指向的组件不存在：${component}（期望文件 ${key}）`)
    return null
  }
  return loader
}

/** 收集所有可渲染的叶子菜单路由 */
export function buildRoutes(tree: MenuNode[]): RouteRecordRaw[] {
  const routes: RouteRecordRaw[] = []

  const walk = (nodes: MenuNode[]) => {
    for (const node of nodes) {
      if (node.type === 1 && node.component) {
        const component = resolveComponent(node.component)
        if (component) {
          routes.push({
            path: toChildPath(node.path),
            name: node.comName || `menu-${node.id}`,
            component,
            meta: {
              title: node.name,
              icon: node.icon,
              access: node.access,
              menuId: node.id,
              public: false,
            },
          })
        }
      }
      if (node.children?.length) walk(node.children)
    }
  }

  walk(tree)
  return routes
}

/** 注册到 AdminLayout 下，返回注册的路由名 */
export function registerDynamicRoutes(router: Router, tree: MenuNode[], parentName = 'adminLayout'): string[] {
  const names: string[] = []
  for (const route of buildRoutes(tree)) {
    router.addRoute(parentName, route)
    names.push(String(route.name))
  }
  return names
}

/** 退出登录时移除，防止下次登录叠加 */
export function clearDynamicRoutes(router: Router, names: string[]) {
  for (const name of names) {
    if (router.hasRoute(name)) router.removeRoute(name)
  }
}
