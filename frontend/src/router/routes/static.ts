import type { RouteRecordRaw } from 'vue-router'

/** 站点占位页：关于 / 生活 / 作品 / Wiki / 博客 在后续里程碑逐个替换 */
const SitePlaceholder = () => import('@/views/site/Placeholder.vue')

/**
 * 静态路由：不需要登录、也不需要从数据库拿。
 *
 * 站点页统一挂在 SiteLayout 下（它就是"全屏 Aurora + 悬浮 Dock + 页脚"）。
 * 后台业务路由由 {@code router/dynamic.ts} 在登录后动态注册到 `adminLayout` 之下。
 */
export const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/SiteLayout.vue'),
    children: [
      {
        path: '',
        name: 'welcome',
        component: () => import('@/views/site/Welcome.vue'),
        meta: { public: true, title: 'watercraft' },
      },
      {
        path: 'catalog',
        name: 'catalog',
        component: () => import('@/views/site/Catalog.vue'),
        meta: { public: true, title: '目录' },
      },
      {
        path: 'about',
        name: 'about',
        component: SitePlaceholder,
        meta: {
          public: true,
          title: '关于我',
          milestone: 'M3b',
          note: '作者简介、简历、图集与时间线。',
        },
      },
      {
        path: 'life',
        name: 'life',
        component: SitePlaceholder,
        meta: {
          public: true,
          title: '生活记录',
          milestone: 'M3b',
          note: '图文随笔与现代浏览器里的 3D 模型展示。',
        },
      },
      {
        path: 'works',
        name: 'works',
        component: SitePlaceholder,
        meta: {
          public: true,
          title: '个人作品',
          milestone: 'M3b',
          note: '作品卡片：技术栈、仓库地址、演示链接。',
        },
      },
      {
        path: 'wiki',
        name: 'wiki',
        component: SitePlaceholder,
        meta: {
          public: true,
          title: 'Caritas Wiki',
          milestone: 'M4',
          note: '词条搜索与阅读，后端 wiki_entry 已就绪。',
        },
      },
      {
        path: 'blog',
        name: 'blog',
        component: SitePlaceholder,
        meta: {
          public: true,
          title: '文章阅读',
          milestone: 'M4',
          note: '文章列表、详情、目录与标签。',
        },
      },
    ],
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
