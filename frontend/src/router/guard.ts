import type { Router } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'
import { clearDynamicRoutes, registerDynamicRoutes } from '@/router/dynamic'

/**
 * 全局守卫。
 *
 * 流程：
 *   1. 首次进入先探一次 /auth/me，确定登录态
 *   2. 公开页直接放行（已登录访问登录页则回后台首页）
 *   3. 未登录 → 去 /admin/login?redirect=...
 *   4. 已登录但动态路由没注册 → 拉菜单、注册、然后**原路重进**（否则匹配不到）
 *   5. 有 meta.access 但没权限 → /403
 */
export function setupGuard(router: Router) {
  router.beforeEach(async (to) => {
    const auth = useAuthStore()
    if (!auth.initialized) {
      await auth.init()
    }

    if (to.meta.public === true) {
      if (to.name === 'adminLogin' && auth.isLoggedIn) {
        return { path: '/admin/dashboard', replace: true }
      }
      return true
    }

    if (!auth.isLoggedIn) {
      return { name: 'adminLogin', query: { redirect: to.fullPath } }
    }

    const menu = useMenuStore()
    if (!menu.routesReady) {
      try {
        const tree = await menu.fetchTree()
        const names = registerDynamicRoutes(router, tree)
        menu.markReady(names)
      } catch {
        // 拉菜单失败通常是登录已过期
        await auth.logout()
        clearDynamicRoutes(router, menu.reset())
        return { name: 'adminLogin', query: { redirect: to.fullPath } }
      }
      // 路由刚注册，需要重新匹配一次
      return { path: to.path, query: to.query, hash: to.hash, replace: true }
    }

    if (to.meta.access && !auth.hasPerm(to.meta.access as string)) {
      return { name: 'forbidden' }
    }

    return true
  })

  router.afterEach((to) => {
    const title = (to.meta.title as string | undefined) ?? ''
    document.title = title ? `${title} · watercraft` : 'watercraft'
  })
}
