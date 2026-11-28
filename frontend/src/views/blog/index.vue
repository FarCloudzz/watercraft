<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import ArticleCard from '@/components/biz/ArticleCard.vue'
import { getArticles, getCategoriesFlat, getTags } from '@/api/blog'
import type { ArticleSummary, BlogCategory, BlogTag } from '@/types/blog'

const route = useRoute()
const router = useRouter()

const PAGE_SIZE = 12

const articles = ref<ArticleSummary[]>([])
const categories = ref<BlogCategory[]>([])
const tags = ref<BlogTag[]>([])
const loading = ref(true)
const errorMessage = ref('')
const total = ref(0)
/** 跳页输入框 */
const jumpInput = ref('')

// ---------------------------------------------------------------- 筛选状态
// 全部来自 URL：这样目录页的「按作者/按标签」能直接链进来，刷新和分享也不丢状态

function firstString(value: unknown): string | undefined {
  const raw = Array.isArray(value) ? value[0] : value
  return typeof raw === 'string' && raw !== '' ? raw : undefined
}

function toId(value: unknown): number | undefined {
  const parsed = Number(firstString(value))
  return Number.isFinite(parsed) && parsed > 0 ? parsed : undefined
}

const categoryId = computed(() => toId(route.query.category))
const tagId = computed(() => toId(route.query.tag))
const author = computed(() => firstString(route.query.author))
const keyword = computed(() => firstString(route.query.q) ?? '')
const pageNum = computed(() => Math.max(1, Number(firstString(route.query.page)) || 1))
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))

const activeTagName = computed(() => tags.value.find((tag) => tag.id === tagId.value)?.name)

/** 改写 URL；没显式给 page 就回到第 1 页 */
function update(patch: Record<string, string | undefined>) {
  const query: Record<string, string> = {}
  for (const [key, value] of Object.entries(route.query)) {
    if (typeof value === 'string' && value) query[key] = value
  }
  for (const [key, value] of Object.entries(patch)) {
    if (value === undefined || value === '') delete query[key]
    else query[key] = value
  }
  if (!('page' in patch)) delete query.page
  router.push({ query })
}

const searchInput = ref(keyword.value)

// ---------------------------------------------------------------- 数据

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getArticles({
      pageNum: pageNum.value,
      pageSize: PAGE_SIZE,
      categoryId: categoryId.value,
      tagId: tagId.value,
      keyword: keyword.value || undefined,
      author: author.value,
    })
    articles.value = result.list
    total.value = result.total
  } catch {
    errorMessage.value = '文章加载失败，请稍后重试'
    articles.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch(
  () => route.query,
  () => {
    searchInput.value = keyword.value
    jumpInput.value = ''
    load()
  },
)

onMounted(async () => {
  load()
  try {
    const [cats, tagList] = await Promise.all([getCategoriesFlat(), getTags()])
    categories.value = cats
    // 导入历史内容后有 160+ 个标签，全部铺开会变成一堵墙，只显示用最多的 20 个
    tags.value = tagList
      .filter((tag) => tag.articleCount > 0)
      .sort((a, b) => b.articleCount - a.articleCount)
      .slice(0, 20)
  } catch {
    // 筛选项加载失败不影响正文
  }
})

// ---------------------------------------------------------------- 交互

function toggleCategory(id?: number) {
  update({ category: id ? String(id) : undefined })
}

function toggleTag(id: number) {
  update({ tag: tagId.value === id ? undefined : String(id) })
}

function submitSearch() {
  update({ q: searchInput.value.trim() || undefined })
}

function clearAll() {
  router.push({ query: {} })
}

function goPage(target: number) {
  const next = Math.min(Math.max(1, target), totalPages.value)
  if (next === pageNum.value) return
  update({ page: String(next) })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function jumpTo() {
  const parsed = Number(jumpInput.value)
  if (!Number.isFinite(parsed) || parsed < 1) return
  goPage(Math.round(parsed))
}

const hasFilter = computed(() => !!(categoryId.value || tagId.value || author.value || keyword.value))
</script>

<template>
  <AuroraBackground>
    <div class="relative z-10 mx-auto w-full max-w-5xl px-4 pb-24 pt-28">
      <header class="mb-8 text-center">
        <h1 class="text-3xl font-bold tracking-tight sm:text-4xl">文章</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">写代码、也写为什么这么写</p>
        <RouterLink
          to="/blog/archive"
          class="mt-3 inline-block text-sm text-zinc-500 underline underline-offset-4 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
        >
          按作者与标签浏览目录 →
        </RouterLink>
      </header>

      <!-- 筛选区 -->
      <div class="mb-8 space-y-3">
        <div class="flex flex-wrap items-center justify-center gap-2">
          <button
            type="button"
            class="rounded-full px-3.5 py-1.5 text-sm transition"
            :class="
              categoryId === undefined
                ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                : 'bg-black/[0.05] text-zinc-600 hover:bg-black/10 dark:bg-white/[0.08] dark:text-zinc-300 dark:hover:bg-white/[0.14]'
            "
            @click="toggleCategory(undefined)"
          >
            全部
          </button>
          <button
            v-for="category in categories"
            :key="category.id"
            type="button"
            class="rounded-full px-3.5 py-1.5 text-sm transition"
            :class="
              categoryId === category.id
                ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                : 'bg-black/[0.05] text-zinc-600 hover:bg-black/10 dark:bg-white/[0.08] dark:text-zinc-300 dark:hover:bg-white/[0.14]'
            "
            @click="toggleCategory(category.id)"
          >
            {{ category.name }}
          </button>
        </div>

        <div v-if="tags.length" class="flex flex-wrap items-center justify-center gap-2">
          <button
            v-for="tag in tags"
            :key="tag.id"
            type="button"
            class="rounded-md px-2 py-1 text-xs transition"
            :class="
              tagId === tag.id
                ? 'bg-sky-600 text-white'
                : 'bg-black/[0.04] text-zinc-500 hover:bg-black/[0.08] dark:bg-white/[0.06] dark:text-zinc-400 dark:hover:bg-white/[0.12]'
            "
            @click="toggleTag(tag.id)"
          >
            #{{ tag.name }}
            <span class="opacity-60">{{ tag.articleCount }}</span>
          </button>
        </div>

        <form class="mx-auto flex max-w-md items-center gap-2" @submit.prevent="submitSearch">
          <input
            v-model="searchInput"
            type="search"
            placeholder="搜索标题或摘要…"
            class="min-w-0 flex-1 rounded-xl border border-black/10 bg-white/70 px-3.5 py-2 text-sm outline-none transition placeholder:text-zinc-400 focus:border-sky-400 focus:ring-2 focus:ring-sky-400/20 dark:border-white/15 dark:bg-white/[0.06] dark:text-zinc-100"
          />
          <button
            type="submit"
            class="shrink-0 rounded-xl bg-zinc-900 px-4 py-2 text-sm font-medium text-white transition hover:bg-zinc-700 dark:bg-white dark:text-zinc-900 dark:hover:bg-zinc-200"
          >
            搜索
          </button>
        </form>

        <div v-if="hasFilter" class="flex flex-wrap items-center justify-center gap-2 text-xs text-zinc-400">
          <span>已筛选</span>
          <span v-if="author" class="rounded bg-black/[0.06] px-2 py-0.5 text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300">
            @{{ author }}
          </span>
          <span v-if="activeTagName" class="rounded bg-sky-50 px-2 py-0.5 text-sky-700 dark:bg-sky-500/15 dark:text-sky-300">
            #{{ activeTagName }}
          </span>
          <span v-if="keyword" class="rounded bg-black/[0.06] px-2 py-0.5 text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300">
            “{{ keyword }}”
          </span>
          <button type="button" class="underline underline-offset-2 hover:text-zinc-600" @click="clearAll">
            清除
          </button>
        </div>
      </div>

      <!-- 列表 -->
      <div v-if="loading" class="py-16 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="errorMessage" class="py-16 text-center">
        <p class="text-sm text-red-500">{{ errorMessage }}</p>
        <button type="button" class="mt-3 text-sm underline" @click="load">重试</button>
      </div>

      <div v-else-if="articles.length === 0" class="py-16 text-center">
        <p class="text-4xl">🍃</p>
        <p class="mt-3 text-sm text-zinc-500">没有匹配的文章</p>
        <button
          v-if="hasFilter"
          type="button"
          class="mt-3 text-sm underline underline-offset-4"
          @click="clearAll"
        >
          清除筛选
        </button>
      </div>

      <div v-else class="grid gap-6 sm:grid-cols-2">
        <ArticleCard
          v-for="(article, index) in articles"
          :key="article.id"
          :article="article"
          :priority="index === 0"
        />
      </div>

      <!-- 分页：928 页只靠上一页/下一页没法用，所以给首页/末页/跳页 -->
      <nav
        v-if="totalPages > 1"
        class="mt-10 flex flex-wrap items-center justify-center gap-2 text-sm"
        aria-label="分页"
      >
        <button
          type="button"
          class="rounded-lg bg-black/[0.05] px-3 py-1.5 transition hover:bg-black/10 disabled:opacity-40 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
          :disabled="pageNum === 1"
          @click="goPage(1)"
        >
          首页
        </button>
        <button
          type="button"
          class="rounded-lg bg-black/[0.05] px-3 py-1.5 transition hover:bg-black/10 disabled:opacity-40 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
          :disabled="pageNum === 1"
          @click="goPage(pageNum - 1)"
        >
          上一页
        </button>

        <form class="mx-1 flex items-center gap-1.5" @submit.prevent="jumpTo">
          <input
            v-model="jumpInput"
            type="text"
            inputmode="numeric"
            :placeholder="String(pageNum)"
            :aria-label="`跳转到页码，共 ${totalPages} 页`"
            class="w-12 rounded-lg border border-black/10 bg-white/70 px-2 py-1.5 text-center outline-none transition focus:border-sky-400 focus:ring-2 focus:ring-sky-400/20 dark:border-white/15 dark:bg-white/[0.06]"
          />
          <span class="text-zinc-400">/ {{ totalPages }}</span>
          <button
            type="submit"
            class="rounded-lg bg-zinc-900 px-2.5 py-1.5 text-xs text-white transition hover:bg-zinc-700 dark:bg-white dark:text-zinc-900"
          >
            跳转
          </button>
        </form>

        <button
          type="button"
          class="rounded-lg bg-black/[0.05] px-3 py-1.5 transition hover:bg-black/10 disabled:opacity-40 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
          :disabled="pageNum === totalPages"
          @click="goPage(pageNum + 1)"
        >
          下一页
        </button>
        <button
          type="button"
          class="rounded-lg bg-black/[0.05] px-3 py-1.5 transition hover:bg-black/10 disabled:opacity-40 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
          :disabled="pageNum === totalPages"
          @click="goPage(totalPages)"
        >
          末页
        </button>
      </nav>

      <p class="mt-8 text-center text-xs text-zinc-400">共 {{ total }} 篇文章</p>
    </div>
  </AuroraBackground>
</template>
