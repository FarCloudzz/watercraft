<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import {
  Avatar,
  Camera,
  Collection,
  Document,
  HomeFilled,
  Setting,
  Star,
} from '@element-plus/icons-vue'
import type { Component } from 'vue'

/**
 * 站点导航。
 *
 * 形态：每个条目「图标在上、文字在下」，一行排开。
 * 去掉了 logo、站名和主题切换按钮 —— 主题默认跟随系统，不再提供手动开关。
 * 也因此必须保留「首页」条目：原来站名兼作回首页的入口，现在没有了。
 */
interface NavItem {
  name: string
  label: string
  to: string
  icon: Component
}

const navItems: NavItem[] = [
  { name: 'welcome', label: '首页', to: '/', icon: HomeFilled },
  { name: 'blog', label: '文章', to: '/blog', icon: Document },
  { name: 'wiki', label: '词条', to: '/wiki', icon: Collection },
  { name: 'works', label: '作品', to: '/works', icon: Star },
  { name: 'life', label: '生活', to: '/life', icon: Camera },
  { name: 'about', label: '关于', to: '/about', icon: Avatar },
  { name: 'admin', label: '后台', to: '/admin/dashboard', icon: Setting },
]

const route = useRoute()
const activeName = computed(() => String(route.name ?? ''))

/** 文章区有列表 / 详情 / 目录三个路由名，都要算「文章」是当前页 */
const BLOG_ROUTE_NAMES = ['blog', 'blogDetail', 'blogArchive']

function isActive(name: string) {
  if (activeName.value === name) return true
  if (name === 'blog') return BLOG_ROUTE_NAMES.includes(activeName.value)
  return false
}
</script>

<template>
  <header
    class="sticky top-0 z-50 h-14 shrink-0 border-b lg:h-12 border-black/[0.06] bg-white/85 backdrop-blur-xl dark:border-white/10 dark:bg-zinc-950/85"
  >
    <nav
      class="mx-auto flex h-full w-full max-w-[1352px] items-center justify-center gap-0.5 px-1 sm:gap-1 sm:px-4"
      aria-label="站点导航"
    >
      <RouterLink
        v-for="item in navItems"
        :key="item.name"
        :to="item.to"
        :aria-current="isActive(item.name) ? 'page' : undefined"
        class="flex min-w-0 flex-1 flex-col items-center justify-center gap-0.5 rounded-lg px-1 py-1.5 transition-colors sm:flex-none sm:px-3 lg:flex-row lg:gap-2 lg:px-3.5 lg:py-1"
        :class="
          isActive(item.name)
            ? 'bg-black/[0.06] text-zinc-900 dark:bg-white/10 dark:text-white'
            : 'text-zinc-500 hover:bg-black/[0.03] hover:text-zinc-800 dark:text-zinc-400 dark:hover:bg-white/[0.06] dark:hover:text-zinc-100'
        "
      >
        <component :is="item.icon" class="size-[18px] shrink-0 lg:size-[20px]" />
        <span class="text-[10px] leading-none sm:text-[11px] lg:text-sm">{{ item.label }}</span>
      </RouterLink>
    </nav>
  </header>
</template>
