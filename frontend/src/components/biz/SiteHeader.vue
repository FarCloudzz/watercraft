<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Avatar, Camera, Collection, Document, Setting, Star } from '@element-plus/icons-vue'
import type { Component } from 'vue'
import SiteMark from '@/components/biz/SiteMark.vue'

/**
 * 站点导航。
 *
 * 第一个入口是站点标记（`SiteMark`），点击回首页 —— 不用「首页」两个字占位。
 * 图标与文字：移动端上下排，PC 左右排。
 */
interface NavItem {
  name: string
  label: string
  to: string
  icon: Component
}

const navItems: NavItem[] = [
  { name: 'blog', label: '文章', to: '/blog', icon: Document },
  { name: 'wiki', label: 'WiKi', to: '/wiki', icon: Collection },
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

const itemClass =
  'flex min-w-0 flex-1 flex-col items-center justify-center gap-0.5 rounded-lg px-1 py-1.5 transition-colors sm:flex-none sm:px-3 lg:flex-row lg:gap-2 lg:px-3.5 lg:py-1'
const activeClass = 'bg-black/[0.06] text-zinc-900 dark:bg-white/10 dark:text-white'
const idleClass =
  'text-zinc-500 hover:bg-black/[0.03] hover:text-zinc-800 dark:text-zinc-400 dark:hover:bg-white/[0.06] dark:hover:text-zinc-100'
</script>

<template>
  <header
    class="sticky top-0 z-50 h-14 shrink-0 border-b border-black/[0.06] bg-white/85 backdrop-blur-xl dark:border-white/10 dark:bg-zinc-950/85 lg:h-12"
  >
    <nav
      class="mx-auto flex h-full w-full max-w-[1352px] items-center justify-center gap-0.5 px-1 sm:gap-1 sm:px-4"
      aria-label="站点导航"
    >
      <!-- 站点标记兼作首页入口 -->
      <RouterLink
        to="/"
        title="返回首页"
        aria-label="watercraft 首页"
        :aria-current="activeName === 'welcome' ? 'page' : undefined"
        class="flex min-w-0 flex-1 items-center justify-center rounded-lg px-1 py-1.5 transition-colors sm:flex-none sm:px-3 lg:px-3.5"
        :class="activeName === 'welcome' ? 'bg-black/[0.06] dark:bg-white/10' : 'hover:bg-black/[0.04] dark:hover:bg-white/[0.06]'"
      >
        <SiteMark />
      </RouterLink>

      <RouterLink
        v-for="item in navItems"
        :key="item.name"
        :to="item.to"
        :aria-current="isActive(item.name) ? 'page' : undefined"
        :class="[itemClass, isActive(item.name) ? activeClass : idleClass]"
      >
        <component :is="item.icon" class="size-[18px] shrink-0 lg:size-[20px]" />
        <span class="text-[10px] leading-none sm:text-[11px] lg:text-sm">{{ item.label }}</span>
      </RouterLink>
    </nav>
  </header>
</template>
