<script setup lang="ts">
import { computed } from 'vue'
import type { Component } from 'vue'
import { useRoute } from 'vue-router'
import { Avatar, Camera, Collection, HomeFilled, Setting, Star } from '@element-plus/icons-vue'
import ThemeToggle from '@/components/biz/ThemeToggle.vue'

/**
 * 站点导航 Dock。
 *
 * 由旧项目的「磁吸放大 Dock」重写而来，**刻意去掉了放大效果**：
 *   - 桌面端悬停会连带放大相邻图标，视觉上一直在动，反而干扰阅读
 *   - 触摸屏没有 hover，放大后卡住不还原（踩过这个坑）
 *   - 图标大小不一，边界全靠间距区分，识别成本高
 *
 * 现在每个图标是固定 40×40 的彩色圆角块：尺寸一致、边界清晰，
 * 悬停只做轻微上浮，激活态用不透明 + 阴影区分。
 */
interface NavItem {
  to: string
  /** 路由名，用于判定激活态（首页 '/' 没有子路径，用 name 更稳） */
  name: string
  label: string
  icon: Component
  /** 图标底色渐变，沿用原有的视觉语言 */
  gradient: string
}

const siteItems: NavItem[] = [
  { to: '/', name: 'welcome', label: '首页', icon: HomeFilled, gradient: 'from-sky-400 to-blue-600' },
  { to: '/catalog', name: 'catalog', label: '目录', icon: Collection, gradient: 'from-emerald-400 to-teal-600' },
  { to: '/about', name: 'about', label: '关于', icon: Avatar, gradient: 'from-amber-400 to-orange-600' },
  { to: '/life', name: 'life', label: '生活', icon: Camera, gradient: 'from-rose-400 to-pink-600' },
  { to: '/works', name: 'works', label: '作品', icon: Star, gradient: 'from-violet-400 to-purple-600' },
]

const adminItem: NavItem = {
  to: '/admin/dashboard',
  name: 'adminDashboard',
  label: '后台',
  icon: Setting,
  gradient: 'from-zinc-500 to-zinc-700',
}

const route = useRoute()
const activeName = computed(() => String(route.name ?? ''))

const isActive = (item: NavItem) => activeName.value === item.name
</script>

<template>
  <nav
    aria-label="站点导航"
    class="flex items-center gap-1.5 rounded-2xl border border-white/50 bg-white/55 p-1.5 shadow-xl shadow-black/5 backdrop-blur-xl dark:border-white/10 dark:bg-black/45"
  >
    <RouterLink
      v-for="item in siteItems"
      :key="item.to"
      :to="item.to"
      :aria-label="item.label"
      :aria-current="isActive(item) ? 'page' : undefined"
      :title="item.label"
      class="group relative flex size-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br text-white transition-all duration-200 ease-out hover:-translate-y-0.5 hover:shadow-md active:translate-y-0 active:scale-95"
      :class="[
        item.gradient,
        isActive(item)
          ? 'scale-105 opacity-100 shadow-lg ring-2 ring-black/10 dark:ring-white/50'
          : 'opacity-70 hover:opacity-100',
      ]"
    >
      <component :is="item.icon" class="size-[18px]" />

      <!-- 悬停提示：触摸设备没有 hover，直接不渲染 -->
      <span
        class="pointer-events-none absolute -bottom-7 left-1/2 hidden -translate-x-1/2 whitespace-nowrap rounded-md bg-zinc-900/90 px-2 py-0.5 text-[11px] font-medium text-white opacity-0 shadow-sm transition-opacity duration-150 group-hover:opacity-100 sm:block"
      >
        {{ item.label }}
      </span>
    </RouterLink>

    <!-- 站点导航 / 工具之间的分隔 -->
    <span class="mx-0.5 h-6 w-px shrink-0 bg-black/10 dark:bg-white/15" aria-hidden="true" />

    <!-- 主题切换：和其它图标一样是 40×40 的方块，只是用中性色区分 -->
    <ThemeToggle
      class="flex size-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-slate-400 to-slate-600 text-white opacity-70 transition-all duration-200 ease-out hover:-translate-y-0.5 hover:opacity-100 hover:shadow-md active:translate-y-0 active:scale-95"
    />

    <RouterLink
      :to="adminItem.to"
      :aria-label="adminItem.label"
      :title="adminItem.label"
      class="group relative flex size-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br text-white transition-all duration-200 ease-out hover:-translate-y-0.5 hover:shadow-md active:translate-y-0 active:scale-95"
      :class="[adminItem.gradient, 'opacity-75 hover:opacity-100']"
    >
      <component :is="adminItem.icon" class="size-[18px]" />

      <span
        class="pointer-events-none absolute -bottom-7 left-1/2 hidden -translate-x-1/2 whitespace-nowrap rounded-md bg-zinc-900/90 px-2 py-0.5 text-[11px] font-medium text-white opacity-0 shadow-sm transition-opacity duration-150 group-hover:opacity-100 sm:block"
      >
        {{ adminItem.label }}
      </span>
    </RouterLink>
  </nav>
</template>
