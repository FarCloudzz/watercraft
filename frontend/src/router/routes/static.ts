import type { RouteRecordRaw } from 'vue-router'

/** 站点占位页：关于 / 生活 / 作品 / Wiki / 博客 在后续里程碑逐个替换 */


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
        // 首页是全屏开场页：不显示顶部导航与页脚，高度锁死一屏，不能滚动
        meta: { public: true, title: 'watercraft', hideHeader: true, hideFooter: true },
      },
      {
        path: 'about',
        name: 'about',
        component: () => import('@/views/site/About.vue'),
        meta: { public: true, title: '关于我' },
      },
      {
        path: 'life',
        name: 'life',
        component: () => import('@/views/site/Life.vue'),
        meta: { public: true, title: '生活记录' },
      },
      {
        path: 'life/:id(\\d+)',
        name: 'lifeDetail',
        component: () => import('@/views/site/LifeDetail.vue'),
        meta: { public: true, title: '生活记录' },
      },
      {
        path: 'works',
        name: 'works',
        component: () => import('@/views/site/Works.vue'),
        meta: { public: true, title: '个人作品' },
      },
      {
        path: 'works/:id(\\d+)',
        name: 'workDetail',
        component: () => import('@/views/site/WorkDetail.vue'),
        meta: { public: true, title: '作品' },
      },
      {
        // WiKi 有两个并列的分类，各自一条路由；/wiki 直接跳到默认分类
        path: 'wiki',
        redirect: '/wiki/caritas',
      },
      {
        path: 'wiki/caritas',
        name: 'wikiCaritas',
        component: () => import('@/views/wiki/index.vue'),
        meta: { public: true, title: 'Caritas', category: 'caritas' },
      },
      {
        path: 'wiki/period',
        name: 'wikiPeriod',
        component: () => import('@/views/wiki/index.vue'),
        meta: { public: true, title: '周期', category: 'period' },
      },
      {
        // 详情带上分类前缀：一是详情页能自然继承分类 tab 的高亮，二是返回时知道回哪个列表。
        // keyword 全站唯一，分类只作上下文，不参与查找。
        path: 'wiki/:category(caritas|period)/:keyword',
        name: 'wikiDetail',
        component: () => import('@/views/wiki/detail.vue'),
        meta: { public: true, title: '词条' },
      },
      {
        path: 'blog',
        name: 'blog',
        component: () => import('@/views/blog/index.vue'),
        // 列表页是 app-shell 布局（卡片区独立滚动、分页钉在底部），
        // 页脚会把文档高度顶出一屏，所以这里不渲染
        meta: { public: true, title: '文章', hideFooter: true, fixedViewport: true },
      },
      {
        path: 'blog/archive',
        name: 'blogArchive',
        component: () => import('@/views/blog/archive.vue'),
        meta: { public: true, title: '文章目录' },
      },
      {
        path: 'blog/:slug',
        name: 'blogDetail',
        component: () => import('@/views/blog/detail.vue'),
        meta: { public: true, title: '文章' },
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
    /**
     * 这里是**静态**子路由：菜单表只登记列表页（/admin/content/article），
     * 编辑器不是导航入口，没必要往 sys_menu 里塞两个隐藏菜单。
     */
    children: [
      {
        path: 'content/article/new',
        name: 'adminArticleNew',
        component: () => import('@/views/admin/content/article/edit.vue'),
        meta: { title: '新建文章', access: 'content:article:create' },
      },
      {
        path: 'content/article/:id(\\d+)',
        name: 'adminArticleEdit',
        component: () => import('@/views/admin/content/article/edit.vue'),
        meta: { title: '编辑文章', access: 'content:article:update' },
      },
        {
          path: 'content/wiki/new',
          name: 'adminWikiNew',
          component: () => import('@/views/admin/content/wiki/edit.vue'),
          meta: { title: '新建词条', access: 'content:wiki:create' },
        },
        {
          path: 'content/wiki/:id(\\d+)',
          name: 'adminWikiEdit',
          component: () => import('@/views/admin/content/wiki/edit.vue'),
          meta: { title: '编辑词条', access: 'content:wiki:update' },
        },
        {
          path: 'content/life/new',
          name: 'adminLifeNew',
          component: () => import('@/views/admin/content/life/edit.vue'),
          meta: { title: '新建生活记录', access: 'content:life:create' },
        },
        {
          path: 'content/life/:id(\\d+)',
          name: 'adminLifeEdit',
          component: () => import('@/views/admin/content/life/edit.vue'),
          meta: { title: '编辑生活记录', access: 'content:life:update' },
        },
        {
          path: 'content/work/new',
          name: 'adminWorkNew',
          component: () => import('@/views/admin/content/work/edit.vue'),
          meta: { title: '新建作品', access: 'content:work:create' },
        },
        {
          path: 'content/work/:id(\\d+)',
          name: 'adminWorkEdit',
          component: () => import('@/views/admin/content/work/edit.vue'),
          meta: { title: '编辑作品', access: 'content:work:update' },
        },
    ],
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
