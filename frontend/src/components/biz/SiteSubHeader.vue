<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getBlogStats } from '@/api/blog'

/**
 * 副导航（仅 PC）。
 *
 * 内容**随所属 tab 变化**：
 *   - 文章：站点作者列表（一共十来人，直接铺开当筛选器）
 *   - WiKi：周期 / 词条
 *   - 其它栏目：暂定，不显示副导航
 *
 * 它挂在主 header 下方、滚动容器**外面**，所以滚动时和 header 一样固定不动。
 * 高度 36px（主 header 48px），字号 12px（主 header 14px）。
 */
interface SubNavItem {
  label: string
  to: string | { path: string; query?: Record<string, string> }
  /** 精确匹配的完整路径（含 query） */
  exact?: string
  /** 前缀匹配 */
  prefix?: string
}

const route = useRoute()

/** 作者筛选里只放「写得够多」的，少于这个篇数的不进副导航 */
const MIN_ARTICLES = 6

const authors = ref<string[]>([])

onMounted(async () => {
  try {
    const stats = await getBlogStats()
    authors.value = stats.authors
      .filter((item) => item.count >= MIN_ARTICLES)
      .map((item) => item.name)
  } catch {
    // 作者列表加载失败就先不显示
  }
})

/** 当前属于哪个 tab */
const tab = computed<'blog' | 'wiki' | 'none'>(() => {
  if (route.path === '/blog' || route.path.startsWith('/blog/')) return 'blog'
  if (route.path === '/wiki' || route.path.startsWith('/wiki/')) return 'wiki'
  return 'none'
})

const items = computed<SubNavItem[]>(() => {
  if (tab.value === 'blog') {
    return [
      { label: '全部', to: { path: '/blog' }, exact: '/blog' },
      // 本站自己写的 4 篇，放在作者前面
      { label: '原创', to: { path: '/blog', query: { original: '1' } }, exact: '/blog?original=1' },
      ...authors.value.map((name) => ({
        label: name,
        to: { path: '/blog', query: { author: name } },
        exact: `/blog?author=${name}`,
      })),
    ]
  }
  if (tab.value === 'wiki') {
    return [
      { label: '周期', to: '/wiki/period', prefix: '/wiki/period' },
      { label: 'Caritas 词条', to: '/wiki', exact: '/wiki' },
    ]
  }
  return []
})

/** 当前项是否高亮：文章区看 query.original / query.author，其它看路径 */
const activeAuthor = computed(() => {
  const value = route.query.author
  return typeof value === 'string' ? value : ''
})

const originalOnly = computed(() => route.query.original === '1')

function isActive(item: SubNavItem) {
  if (tab.value === 'blog') {
    if (item.label === '全部') return !activeAuthor.value && !originalOnly.value
    if (item.label === '原创') return originalOnly.value && !activeAuthor.value
    return activeAuthor.value === item.label
  }
  if (tab.value === 'wiki') {
    // 周期更具体，先判它；剩下的 /wiki/** 都算「Caritas 词条」，
    // 这样词条详情页（/wiki/caritas）也能亮着对应 tab
    if (item.label === '周期') return route.path.startsWith('/wiki/period')
    return !route.path.startsWith('/wiki/period')
  }
  if (item.exact) return route.path === item.exact
  if (item.prefix) return route.path.startsWith(item.prefix)
  return false
}

const visible = computed(() => items.value.length > 0)
</script>

<template>
  <div
    v-if="visible"
    class="hidden h-9 shrink-0 items-center border-b border-black/[0.06] bg-white/60 backdrop-blur dark:border-white/10 dark:bg-zinc-900/60 lg:flex"
  >
    <div class="mx-auto flex h-full w-full max-w-[1352px] items-center overflow-x-auto px-3">
      <nav class="mx-auto flex shrink-0 items-center gap-0.5" aria-label="副导航">
        <RouterLink
          v-for="item in items"
          :key="item.label"
          :to="item.to"
          :aria-current="isActive(item) ? 'page' : undefined"
          class="whitespace-nowrap px-2.5 py-1 text-[13px] transition-colors"
          :class="
            isActive(item)
              ? 'font-medium text-sky-600 dark:text-sky-400'
              : 'text-zinc-500 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-zinc-100'
          "
        >
          {{ item.label }}
        </RouterLink>
      </nav>
    </div>
  </div>
</template>
