import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

/**
 * 静态路由（公开可访问）。
 *
 * 后台 /admin/** 属于动态路由，M1 登录后由 GET /menus/routes 注册，
 * 所以这里先不放占位。
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'welcome',
    component: () => import('@/views/site/Welcome.vue'),
    meta: { public: true, title: 'watercraft' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { public: true, title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

export default router
