import type { Router } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'
import { clearDynamicRoutes, registerDynamicRoutes } from '@/router/dynamic'
import { rememberSitePath } from '@/utils/lastSite'

/**
 * 全局守卫。
 *
 * 关键点：后台路由是登录后从 `/menus/routes` 动态注册的，所以**首次进入 /admin/xxx 时
 * 它根本还不存在**，会被兜底路由 `/:pathMatch(.*)*` 先匹配上。
 *
 * 因此不能按 `meta.public` 判断放行 —— 兜底路由也是 public 的，会导致刚登录完直接看到 404。
 * 正确的顺序是：先看是不是后台路径 → 保证登录 → 保证动态路由已注册 → 再判断权限。
 */
export function setupGuard(router: Router) {
  router.beforeEach(async (to) => {
    const auth = useAuthStore()
    const isAdminPath = to.path === '/admin' || to.path.startsWith('/admin/')

    // 只有进后台才需要知道登录态：公开页不做 /auth/me 探测，免得控制台多一条 401
    if (isAdminPath && !auth.initialized) {
      await auth.init()
    }

    // 1) 登录页：已登录就回后台首页，否则放行
    if (to.name === 'adminLogin') {
      return auth.isLoggedIn ? { path: '/admin/dashboard', replace: true } : true
    }

    // 2) 后台路径
    if (isAdminPath) {
      if (!auth.isLoggedIn) {
        return { name: 'adminLogin', query: { redirect: to.fullPath } }
      }

      const menu = useMenuStore()
      if (!menu.routesReady) {
        try {
          const tree = await menu.fetchTree()
          menu.markReady(registerDynamicRoutes(router, tree))
        } catch {
          // 拉菜单失败通常是登录已过期
          await auth.logout()
          clearDynamicRoutes(router, menu.reset())
          return { name: 'adminLogin', query: { redirect: to.fullPath } }
        }
        // 路由刚注册，重新匹配一次；此时 /admin/xxx 才能真正命中
        return { path: to.path, query: to.query, hash: to.hash, replace: true }
      }

      if (to.meta.access && !auth.hasPerm(to.meta.access as string)) {
        return { name: 'forbidden' }
      }

      return true
    }

    // 3) 其余路径：公开页、以及真正的 404
    return true
  })

  router.afterEach((to) => {
    const title = (to.meta.title as string | undefined) ?? ''
    document.title = title ? `${title} · watercraft` : 'watercraft'

    // 记住停留过的站点页面，后台「返回站点」用它回去
    if (to.name !== 'forbidden' && to.name !== 'notFound') {
      rememberSitePath(to.fullPath)
    }
  })
}
