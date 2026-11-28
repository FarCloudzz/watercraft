<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getWikiEntry } from '@/api/wiki'
import type { WikiDetail } from '@/types/wiki'
import { formatDate } from '@/utils/date'

/**
 * 词条阅读页。
 *
 * URL 形如 `/wiki/caritas/caritas`：分类前缀只作上下文（高亮、返回目标），
 * keyword 本身全站唯一，查找只用它。
 *
 * 和文章详情的区别：没有阅读量、没有标签、没有上下篇——
 * 词条是"一页长期维护的说明"，读者通常是从别的页面链过来的。
 */
const route = useRoute()

const entry = ref<WikiDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

const keyword = computed(() => String(route.params.keyword ?? ''))
const categoryParam = computed(() => (route.params.category === 'period' ? 'period' : 'caritas'))

/** 返回列表的目标：优先用词条自己的分类，加载完成前用 URL 里的分类 */
const backTo = computed(() => `/${'wiki'}/${entry.value?.category ?? categoryParam.value}`)

const CATEGORY_LABEL: Record<string, string> = { caritas: 'Caritas', period: '周期' }
const categoryLabel = computed(() => CATEGORY_LABEL[entry.value?.category ?? categoryParam.value] ?? '')

async function load(target: string) {
  loading.value = true
  notFound.value = false
  entry.value = null

  try {
    const detail = await getWikiEntry(target)
    entry.value = detail
    document.title = `${detail.title} · watercraft WiKi`
  } catch {
    notFound.value = true
  } finally {
    loading.value = false
  }
}

onMounted(() => load(keyword.value))

watch(keyword, (next) => {
  if (next) {
    load(next)
    window.scrollTo({ top: 0 })
  }
})
</script>

<template>
  <div class="min-h-full bg-white select-text dark:bg-zinc-950">
    <div class="mx-auto w-full max-w-3xl px-3 pb-16 pt-4 lg:px-4">
      <RouterLink
        :to="backTo"
        class="mb-6 inline-flex items-center gap-1.5 text-sm text-zinc-500 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到{{ categoryLabel }}词条列表
      </RouterLink>

      <div v-if="loading" class="py-24 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="notFound" class="py-24 text-center">
        <p class="text-5xl">📖</p>
        <p class="mt-4 text-lg font-medium">这个词条不存在</p>
        <p class="mt-1 text-sm text-zinc-500">可能是链接过期，或者它还是草稿</p>
        <RouterLink
          :to="backTo"
          class="mt-6 inline-block rounded-xl bg-zinc-900 px-4 py-2 text-sm text-white dark:bg-white dark:text-zinc-900"
        >
          返回词条列表
        </RouterLink>
      </div>

      <article v-else-if="entry">
        <header class="mb-8 border-b border-black/[0.06] pb-5 dark:border-white/10">
          <h1 class="text-2xl font-bold leading-tight tracking-tight sm:text-3xl">
            {{ entry.title }}
          </h1>
          <div class="mt-3 flex flex-wrap items-center gap-x-3 gap-y-1 text-xs text-zinc-500 dark:text-zinc-400">
            <span class="rounded bg-sky-50 px-2 py-0.5 text-sky-700 dark:bg-sky-500/15 dark:text-sky-300">
              {{ categoryLabel }}
            </span>
            <!-- keyword 和标题一样时就不重复显示了（比如「周期」这种词条） -->
            <span
              v-if="entry.keyword !== entry.title"
              class="rounded bg-black/[0.05] px-2 py-0.5 dark:bg-white/[0.08]"
            >
              {{ entry.keyword }}
            </span>
            <span>最后更新 {{ formatDate(entry.updatedAt) }}</span>
            <span v-if="entry.version > 0">第 {{ entry.version + 1 }} 版</span>
          </div>
        </header>

        <!-- contentHtml 由后端渲染并经 jsoup 白名单消毒，可直接 v-html -->
        <div class="article-content" v-html="entry.contentHtml" />

        <footer class="mt-14 border-t border-black/[0.06] pt-5 dark:border-white/10">
          <RouterLink
            :to="backTo"
            class="text-sm text-zinc-500 underline underline-offset-4 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
          >
            ← 回到{{ categoryLabel }}词条列表
          </RouterLink>
        </footer>
      </article>
    </div>
  </div>
</template>
