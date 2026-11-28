import type { RouteRecordRaw } from 'vue-router'

/**
 * 静态路由：不需要登录、也不需要从数据库拿。
 *
 * 后台业务路由由 {@code router/dynamic.ts} 在登录后动态注册到 `adminLayout` 之下。
 * 注意 catch-all 放在最后，但 Vue Router 4 是按路径打分匹配的，动态路由注册后仍会优先命中。
 */
export const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'welcome',
    component: () => import('@/views/site/Welcome.vue'),
    meta: { public: true, title: 'watercraft' },
  },
  {
    path: '/admin/login',
    name: 'adminLogin',
    component: () => import('@/views/admin/login/index.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/admin',
    name: 'adminLayout',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    children: [],
  },
  {
    path: '/403',
    name: 'forbidden',
    component: () => import('@/views/error/Forbidden.vue'),
    meta: { public: true, title: '无权限' },
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    component: () => import('@/views/error/NotFound.vue'),
    meta: { public: true, title: '页面不存在' },
  },
]
