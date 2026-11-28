<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getWikiEntries } from '@/api/wiki'
import type { WikiCategory, WikiSummary } from '@/types/wiki'
import { fromNow } from '@/utils/date'

/**
 * 词条列表。
 *
 * 结构和文章列表一致（搜索框固定、列表滚动），但内容少得多：
 * 词条是"长期维护的一页"，不需要分页，一次拉到 50 条足够。
 */
const PAGE_SIZE = 50

const route = useRoute()
const router = useRouter()

const entries = ref<WikiSummary[]>([])
const total = ref(0)
const loading = ref(true)
const errorMessage = ref('')

const category = computed<WikiCategory>(() =>
  route.meta.category === 'period' ? 'period' : 'caritas',
)

const keyword = computed(() => {
  const raw = route.query.q
  return typeof raw === 'string' ? raw : ''
})

const searchInput = ref(keyword.value)
const hasQuery = computed(() => keyword.value.trim() !== '')

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getWikiEntries({
      pageNum: 1,
      pageSize: PAGE_SIZE,
      query: keyword.value.trim() || undefined,
      category: category.value,
    })
    entries.value = result.list
    total.value = result.total
  } catch {
    errorMessage.value = '词条加载失败，请稍后重试'
    entries.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function submitSearch() {
  const next = searchInput.value.trim()
  router.push({ query: next ? { q: next } : {} })
}

function clearSearch() {
  searchInput.value = ''
  router.push({ query: {} })
}

onMounted(load)

// 切换分类（Caritas / 周期）时重新拉
watch(
  () => category.value,
  () => {
    searchInput.value = ''
    load()
  },
)

// route.query 变化时重新拉（搜索/清除都走这里）
watch(
  () => keyword.value,
  () => {
    searchInput.value = keyword.value
    load()
  },
)
</script>

<template>
  <div class="flex h-full min-h-0 flex-col overflow-hidden">
    <div class="mx-auto flex h-full w-full max-w-[1352px] flex-col px-2 pb-2 pt-2 lg:px-3">
      <form class="mb-2 flex shrink-0 items-center gap-2" @submit.prevent="submitSearch">
        <input
          v-model="searchInput"
          type="search"
          placeholder="搜索词条（关键词或标题）…"
          class="min-w-0 flex-1 rounded-xl border border-black/10 bg-white px-3.5 py-2 text-sm outline-none transition placeholder:text-zinc-400 focus:border-sky-400 focus:ring-2 focus:ring-sky-400/20 dark:border-white/15 dark:bg-zinc-900 dark:text-zinc-100"
        />
        <button
          type="submit"
          class="shrink-0 rounded-xl bg-zinc-900 px-4 py-2 text-sm font-medium text-white transition hover:bg-zinc-700 dark:bg-white dark:text-zinc-900 dark:hover:bg-zinc-200"
        >
          搜索
        </button>
      </form>

      <div v-if="hasQuery" class="mb-2 flex shrink-0 items-center gap-2 text-xs text-zinc-400">
        <span>搜索</span>
        <span class="rounded bg-black/[0.06] px-2 py-0.5 text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300">
          “{{ keyword }}”
        </span>
        <button type="button" class="underline underline-offset-2 hover:text-zinc-600" @click="clearSearch">
          清除
        </button>
      </div>

      <div class="min-h-0 flex-1 overflow-y-auto overscroll-contain pr-0.5 sm:pr-2">
        <div v-if="loading" class="py-16 text-center text-sm text-zinc-400">加载中…</div>

        <div v-else-if="errorMessage" class="py-16 text-center">
          <p class="text-sm text-red-500">{{ errorMessage }}</p>
          <button type="button" class="mt-3 text-sm underline" @click="load">重试</button>
        </div>

        <div v-else-if="entries.length === 0" class="py-16 text-center">
          <p class="text-4xl">📖</p>
          <p class="mt-3 text-sm text-zinc-500">
            {{ hasQuery ? '没有匹配的词条' : '还没有词条' }}
          </p>
          <button v-if="hasQuery" type="button" class="mt-3 text-sm underline underline-offset-4" @click="clearSearch">
            清除搜索
          </button>
        </div>

        <div v-else class="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
          <RouterLink
            v-for="entry in entries"
            :key="entry.id"
            :to="{ name: 'wikiDetail', params: { category: entry.category, keyword: entry.keyword } }"
            class="group flex flex-col rounded-xl border border-black/[0.08] bg-white p-3 transition hover:-translate-y-0.5 hover:shadow-md dark:border-white/[0.12] dark:bg-zinc-900"
          >
            <h2 class="text-sm font-semibold text-zinc-800 transition-colors group-hover:text-sky-600 lg:text-base dark:text-zinc-100 dark:group-hover:text-sky-400">
              {{ entry.title }}
            </h2>
            <p class="mt-1 line-clamp-3 text-xs leading-relaxed text-zinc-500 dark:text-zinc-400">
              {{ entry.excerpt }}
            </p>
            <div class="mt-2 flex items-center gap-2 text-[11px] text-zinc-400">
              <span class="rounded bg-black/[0.05] px-1.5 py-0.5 dark:bg-white/[0.08]">{{ entry.keyword }}</span>
              <span>{{ fromNow(entry.updatedAt) }}</span>
            </div>
          </RouterLink>
        </div>

        <p v-if="!loading && !errorMessage && entries.length > 0" class="mt-3 text-center text-xs text-zinc-400">
          共 {{ total }} 个词条
        </p>
      </div>
    </div>
  </div>
</template>
