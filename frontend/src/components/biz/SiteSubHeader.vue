<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

/**
 * 副导航（仅 PC）。
 *
 * 挂在主 header 下方、滚动容器**外面**，所以它和 header 一样是固定的——
 * 页面滚动时不会跟着走。
 * 高度 36px（主 header 是 48px），字号 12px（主 header 是 14px）。
 *
 * 内容暂定「周期 / 词条」两项，以后按 Wiki 的实际结构再加。
 */
interface SubNavItem {
  label: string
  to: string
  /** 判断是否高亮的路径前缀 */
  match: string
}

const items: SubNavItem[] = [
  { label: '周期', to: '/wiki/period', match: '/wiki/period' },
  { label: '词条', to: '/wiki', match: '/wiki' },
]

const route = useRoute()

function isActive(item: SubNavItem) {
  // 「词条」用前缀匹配会和 /wiki/period 冲突，所以优先判断更具体的路径
  if (item.to === '/wiki') return route.path === '/wiki'
  return route.path.startsWith(item.match)
}

const current = computed(() => route.path)
</script>

<template>
  <div
    class="hidden h-9 shrink-0 items-center border-b border-black/[0.06] bg-white/60 backdrop-blur dark:border-white/10 dark:bg-zinc-900/60 lg:flex"
  >
    <nav class="mx-auto flex w-full max-w-[1352px] items-center gap-1 px-3" aria-label="Wiki 导航">
      <RouterLink
        v-for="item in items"
        :key="item.to"
        :to="item.to"
        :aria-current="isActive(item) ? 'page' : undefined"
        class="rounded-md px-2.5 py-1 text-xs transition-colors"
        :class="
          isActive(item)
            ? 'bg-black/[0.06] font-medium text-zinc-900 dark:bg-white/10 dark:text-white'
            : 'text-zinc-500 hover:bg-black/[0.03] hover:text-zinc-800 dark:text-zinc-400 dark:hover:bg-white/[0.06] dark:hover:text-zinc-100'
        "
      >
        {{ item.label }}
      </RouterLink>
      <span class="sr-only">{{ current }}</span>
    </nav>
  </div>
</template>
