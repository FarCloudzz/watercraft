<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ThemeToggle from '@/components/biz/ThemeToggle.vue'

/**
 * 站点顶部导航。
 *
 * 由悬浮 Dock / 目录页演进而来：所有栏目都直接放在这里。
 * 不含「首页」——左上角的站名本身就是回首页的入口，再放一个按钮是重复的。
 */
const navItems = [
  { name: 'blog', label: '文章', to: '/blog' },
  { name: 'wiki', label: '词条', to: '/wiki' },
  { name: 'works', label: '作品', to: '/works' },
  { name: 'life', label: '生活', to: '/life' },
  { name: 'about', label: '关于', to: '/about' },
]

const route = useRoute()
const activeName = computed(() => String(route.name ?? ''))
const menuOpen = ref(false)

/**
 * 文章区有列表 / 详情 / 目录三个路由名，都要算「文章」是当前页，
 * 否则点进一篇文章后顶部导航就没有高亮了。
 */
const BLOG_ROUTE_NAMES = ['blog', 'blogDetail', 'blogArchive']

function isActive(name: string) {
  if (activeName.value === name) return true
  if (name === 'blog') return BLOG_ROUTE_NAMES.includes(activeName.value)
  return false
}

// 路由一变（点链接或前进后退）就收起移动端菜单
watch(
  () => route.fullPath,
  () => {
    menuOpen.value = false
  },
)
</script>

<template>
  <header
    class="sticky top-0 z-50 h-16 border-b border-black/[0.06] bg-white/80 backdrop-blur-xl dark:border-white/10 dark:bg-zinc-950/80"
  >
    <div class="mx-auto flex h-full w-full max-w-6xl items-center gap-3 px-4">
      <!-- 站名兼作「回首页」入口，所以导航里不放首页 -->
      <RouterLink to="/" title="返回首页" aria-label="watercraft 首页" class="flex shrink-0 items-center gap-2">
        <span
          class="flex size-7 items-center justify-center rounded-lg bg-gradient-to-br from-sky-400 via-indigo-500 to-purple-500 text-sm font-bold text-white"
          aria-hidden="true"
        >
          水
        </span>
        <span class="text-base font-semibold tracking-tight">watercraft</span>
      </RouterLink>

      <!-- 桌面导航 -->
      <nav class="ml-4 hidden items-center gap-1 md:flex" aria-label="站点导航">
        <RouterLink
          v-for="item in navItems"
          :key="item.name"
          :to="item.to"
          :aria-current="isActive(item.name) ? 'page' : undefined"
          class="rounded-lg px-3 py-1.5 text-sm transition"
          :class="
            isActive(item.name)
              ? 'bg-black/[0.06] font-medium text-zinc-900 dark:bg-white/10 dark:text-white'
              : 'text-zinc-600 hover:bg-black/[0.04] hover:text-zinc-900 dark:text-zinc-300 dark:hover:bg-white/[0.06] dark:hover:text-white'
          "
        >
          {{ item.label }}
        </RouterLink>
      </nav>

      <div class="ml-auto flex items-center gap-1">
        <ThemeToggle
          class="flex size-9 items-center justify-center rounded-lg text-zinc-600 transition hover:bg-black/[0.05] dark:text-zinc-300 dark:hover:bg-white/10"
        />

        <RouterLink
          to="/admin/dashboard"
          class="hidden rounded-lg px-3 py-1.5 text-sm text-zinc-600 transition hover:bg-black/[0.04] hover:text-zinc-900 sm:block dark:text-zinc-300 dark:hover:bg-white/[0.06] dark:hover:text-white"
        >
          后台
        </RouterLink>

        <!-- 移动端菜单按钮 -->
        <button
          type="button"
          class="flex size-9 items-center justify-center rounded-lg text-zinc-600 transition hover:bg-black/[0.05] md:hidden dark:text-zinc-300 dark:hover:bg-white/10"
          :aria-expanded="menuOpen"
          aria-label="打开菜单"
          @click="menuOpen = !menuOpen"
        >
          <svg v-if="!menuOpen" viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M4 7h16M4 12h16M4 17h16" stroke-linecap="round" />
          </svg>
          <svg v-else viewBox="0 0 24 24" class="size-5" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M6 6l12 12M18 6L6 18" stroke-linecap="round" />
          </svg>
        </button>
      </div>
    </div>

    <!-- 移动端展开面板 -->
    <nav
      v-if="menuOpen"
      class="border-t border-black/[0.06] px-3 pb-3 pt-1 md:hidden dark:border-white/10"
      aria-label="站点导航"
    >
      <RouterLink
        v-for="item in navItems"
        :key="item.name"
        :to="item.to"
        :aria-current="isActive(item.name) ? 'page' : undefined"
        class="block rounded-lg px-3 py-2.5 text-sm transition"
        :class="
          isActive(item.name)
            ? 'bg-black/[0.06] font-medium text-zinc-900 dark:bg-white/10 dark:text-white'
            : 'text-zinc-600 hover:bg-black/[0.04] dark:text-zinc-300 dark:hover:bg-white/[0.06]'
        "
      >
        {{ item.label }}
      </RouterLink>
      <RouterLink
        to="/admin/dashboard"
        class="block rounded-lg px-3 py-2.5 text-sm text-zinc-600 transition hover:bg-black/[0.04] dark:text-zinc-300 dark:hover:bg-white/[0.06]"
      >
        后台
      </RouterLink>
    </nav>
  </header>
</template>
