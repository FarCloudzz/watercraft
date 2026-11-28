<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import ArticleCard from '@/components/biz/ArticleCard.vue'
import { getArticles, getCategoriesFlat, getTags } from '@/api/blog'
import type { ArticleSummary, BlogCategory, BlogTag } from '@/types/blog'

const PAGE_SIZE = 6

const articles = ref<ArticleSummary[]>([])
const categories = ref<BlogCategory[]>([])
const tags = ref<BlogTag[]>([])

const loading = ref(true)
const errorMessage = ref('')

const categoryId = ref<number | undefined>(undefined)
const tagId = ref<number | undefined>(undefined)
/** 已生效的搜索词（点搜索/回车才更新） */
const keyword = ref('')
/** 输入框里的内容 */
const searchInput = ref('')

const pageNum = ref(1)
const total = ref(0)

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))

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

function resetAndLoad() {
  pageNum.value = 1
  load()
}

function toggleCategory(id?: number) {
  categoryId.value = categoryId.value === id ? undefined : id
}

function toggleTag(id: number) {
  tagId.value = tagId.value === id ? undefined : id
}

function applySearch() {
  keyword.value = searchInput.value.trim()
}

function goPage(target: number) {
  if (target < 1 || target > totalPages.value || target === pageNum.value) return
  pageNum.value = target
  load()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function clearFilters() {
  categoryId.value = undefined
  tagId.value = undefined
  keyword.value = ''
  searchInput.value = ''
}

watch([categoryId, tagId, keyword], resetAndLoad)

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
</script>

<template>
  <AuroraBackground>
    <div class="relative z-10 mx-auto w-full max-w-5xl px-4 pb-24 pt-28">
      <header class="mb-8 text-center">
        <h1 class="text-3xl font-bold tracking-tight sm:text-4xl">文章</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          写代码、也写为什么这么写
        </p>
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

        <form class="mx-auto flex max-w-md items-center gap-2" @submit.prevent="applySearch">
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

        <div
          v-if="categoryId || tagId || keyword"
          class="text-center text-xs text-zinc-400"
        >
          已筛选
          <button type="button" class="ml-1 underline underline-offset-2 hover:text-zinc-600" @click="clearFilters">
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
          v-if="categoryId || tagId || keyword"
          type="button"
          class="mt-3 text-sm underline underline-offset-4"
          @click="clearFilters"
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

      <!-- 分页 -->
      <nav v-if="totalPages > 1" class="mt-10 flex items-center justify-center gap-2 text-sm" aria-label="分页">
        <button
          type="button"
          class="rounded-lg px-3 py-1.5 transition disabled:opacity-40"
          :class="'bg-black/[0.05] hover:bg-black/10 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]'"
          :disabled="pageNum === 1"
          @click="goPage(pageNum - 1)"
        >
          上一页
        </button>
        <span class="px-2 text-zinc-500">{{ pageNum }} / {{ totalPages }}</span>
        <button
          type="button"
          class="rounded-lg px-3 py-1.5 transition disabled:opacity-40"
          :class="'bg-black/[0.05] hover:bg-black/10 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]'"
          :disabled="pageNum === totalPages"
          @click="goPage(pageNum + 1)"
        >
          下一页
        </button>
      </nav>

      <p class="mt-8 text-center text-xs text-zinc-400">共 {{ total }} 篇文章</p>
    </div>
  </AuroraBackground>
</template>
