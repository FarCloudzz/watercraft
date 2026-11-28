<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ArticleCard from '@/components/biz/ArticleCard.vue'
import { getArticles, getCategoriesFlat, getTags } from '@/api/blog'
import type { ArticleSummary, BlogCategory, BlogTag } from '@/types/blog'

const route = useRoute()
const router = useRouter()

/**
 * 每页固定 12 篇。配合 ArticleCard 的固定 200px 高度，
 * 一页的高度是恒定的（6 行 × 200 + 5 × 24 间距），底部分页器不会跳。
 */
const PAGE_SIZE = 30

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

/** 实际已加载到第几页（移动端无限滚动会往后追加，桌面端由分页器驱动） */
const loadedPage = ref(1)
const loadingMore = ref(false)
/** 列表底部哨兵：进入视口就加载下一页（仅移动端） */
const sentinel = ref<HTMLElement | null>(null)
const scrollRoot = ref<HTMLElement | null>(null)
let observer: IntersectionObserver | undefined
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))

const activeTagName = computed(() => tags.value.find((tag) => tag.id === tagId.value)?.name)
const activeCategoryName = computed(
  () => categories.value.find((item) => item.id === categoryId.value)?.name,
)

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

async function load(append = false) {
  if (append) loadingMore.value = true
  else loading.value = true
  if (!append) errorMessage.value = ''

  const targetPage = append ? loadedPage.value : pageNum.value
  try {
    const result = await getArticles({
      pageNum: targetPage,
      pageSize: PAGE_SIZE,
      categoryId: categoryId.value,
      tagId: tagId.value,
      keyword: keyword.value || undefined,
      author: author.value,
    })
    articles.value = append ? [...articles.value, ...result.list] : result.list
    total.value = result.total
    loadedPage.value = targetPage
  } catch {
    if (!append) {
      errorMessage.value = '文章加载失败，请稍后重试'
      articles.value = []
      total.value = 0
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/** 移动端：底部哨兵进入视口就追加下一页（桌面端有分页器，不触发） */
function setupSentinel() {
  observer?.disconnect()
  if (!sentinel.value || !scrollRoot.value) return

  observer = new IntersectionObserver(
    (entries) => {
      if (!entries[0]?.isIntersecting) return
      if (!window.matchMedia('(max-width: 1023px)').matches) return
      if (loading.value || loadingMore.value) return
      if (loadedPage.value >= totalPages.value) return
      loadedPage.value += 1
      load(true)
    },
    { root: scrollRoot.value, rootMargin: '300px' },
  )
  observer.observe(sentinel.value)
}

onBeforeUnmount(() => observer?.disconnect())

watch(
  () => route.query,
  () => {
    searchInput.value = keyword.value
    jumpInput.value = ''
    load()
  },
)

onMounted(async () => {
  await load()
  await nextTick()
  setupSentinel()
  try {
    const [cats, tagList] = await Promise.all([getCategoriesFlat(), getTags()])
    categories.value = cats
    // 导入历史内容后有 160+ 个标签，全铺开会变成一堵墙，只显示用最多的 20 个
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
  <!-- 阅读页不用极光背景：大面积流动的渐变动画在长时间阅读时很伤眼 -->
  <div class="flex h-full min-h-0 flex-col overflow-hidden">
    <div class="mx-auto flex h-full w-full max-w-[1352px] flex-col px-2 pb-2 pt-2 lg:pb-3 lg:pt-3">
      <!-- 标题栏不显示；留一个只有读屏软件能看到的 h1，别让页面没有主标题 -->
      <h1 class="sr-only">文章</h1>

      <!-- 桌面：正文在左、筛选在右；移动：筛选在上、正文在下 -->
      <div class="flex min-h-0 flex-1 gap-2 lg:gap-3">
        <!-- ============ 正文列 ============ -->
        <div class="flex min-w-0 flex-1 flex-col">
          <form class="mb-2 flex shrink-0 items-center gap-2 lg:mb-3" @submit.prevent="submitSearch">
            <input
              v-model="searchInput"
              type="search"
              placeholder="搜索标题或摘要…"
              class="min-w-0 flex-1 rounded-xl border border-black/10 bg-white px-3.5 py-2 text-sm outline-none transition placeholder:text-zinc-400 focus:border-sky-400 focus:ring-2 focus:ring-sky-400/20 dark:border-white/15 dark:bg-zinc-900 dark:text-zinc-100"
            />
            <button
              type="submit"
              class="shrink-0 rounded-xl bg-zinc-900 px-4 py-2 text-sm font-medium text-white transition hover:bg-zinc-700 dark:bg-white dark:text-zinc-900 dark:hover:bg-zinc-200"
            >
              搜索
            </button>
          </form>

          <div v-if="hasFilter" class="mb-2 flex flex-wrap items-center gap-2 text-xs text-zinc-400 lg:mb-3">
            <span>已筛选</span>
            <span v-if="activeCategoryName" class="rounded bg-black/[0.06] px-2 py-0.5 text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300">
              {{ activeCategoryName }}
            </span>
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

          <!-- 唯一滚动的区域：搜索框与分页因此始终停在原位 -->
          <div ref="scrollRoot" class="min-h-0 flex-1 overflow-y-auto overscroll-contain pr-0.5 sm:pr-2">
            <div v-if="loading" class="py-16 text-center text-sm text-zinc-400">加载中…</div>

          <div v-else-if="errorMessage" class="py-16 text-center">
            <p class="text-sm text-red-500">{{ errorMessage }}</p>
            <button type="button" class="mt-3 text-sm underline" @click="load()">重试</button>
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

            <div v-else class="grid grid-cols-2 items-start gap-2 sm:gap-3 lg:grid-cols-3">
              <ArticleCard
                v-for="(article, index) in articles"
                :key="article.id"
                :article="article"
                :priority="index === 0"
              />
            </div>

            <!-- 移动端无限滚动：哨兵进入视口就追加下一页（桌面端由分页器控制，不触发） -->
            <div ref="sentinel" class="h-6" aria-hidden="true" />
            <p v-if="loadingMore" class="pb-2 text-center text-xs text-zinc-400">加载中…</p>
          </div>

          <!-- 分页：卡片高度固定后，这里的位置也就是固定的 -->
          <nav
            v-if="totalPages > 1"
            class="mt-2 hidden shrink-0 flex-nowrap items-center justify-center gap-1.5 text-xs sm:mt-4 sm:gap-2 sm:text-sm lg:flex"
            aria-label="分页"
          >
            <button
              type="button"
              class="rounded-lg bg-black/[0.05] px-2 py-1.5 transition hover:bg-black/10 disabled:opacity-40 sm:px-3 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
              :disabled="pageNum === 1"
              @click="goPage(1)"
            >
              首页
            </button>
            <button
              type="button"
              class="rounded-lg bg-black/[0.05] px-2 py-1.5 transition hover:bg-black/10 disabled:opacity-40 sm:px-3 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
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
                class="w-12 rounded-lg border border-black/10 bg-white px-2 py-1.5 text-center outline-none transition focus:border-sky-400 focus:ring-2 focus:ring-sky-400/20 dark:border-white/15 dark:bg-zinc-900"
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
              class="rounded-lg bg-black/[0.05] px-2 py-1.5 transition hover:bg-black/10 disabled:opacity-40 sm:px-3 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
              :disabled="pageNum === totalPages"
              @click="goPage(pageNum + 1)"
            >
              下一页
            </button>
            <button
              type="button"
              class="rounded-lg bg-black/[0.05] px-2 py-1.5 transition hover:bg-black/10 disabled:opacity-40 sm:px-3 dark:bg-white/[0.08] dark:hover:bg-white/[0.14]"
              :disabled="pageNum === totalPages"
              @click="goPage(totalPages)"
            >
              末页
            </button>
          </nav>


        </div>

        <!-- ============ 侧栏 ============ -->
        <!--
          min-w-0 不能省：grid 子项默认 min-width:auto，标签那一行（20 个 chip 横排）
          会把整列撑到 900px 宽，导致整页横向滚动。
        -->
        <aside class="hidden min-w-0 shrink-0 space-y-3 lg:block lg:w-[250px] lg:overflow-y-auto lg:pr-1 lg:space-y-5">
          <section
            class="hidden rounded-2xl border border-black/[0.06] bg-white p-3 dark:border-white/10 dark:bg-zinc-900 lg:block lg:p-4"
          >
            <RouterLink
              to="/blog/archive"
              class="flex items-center justify-between gap-2 text-sm text-zinc-600 transition hover:text-zinc-900 dark:text-zinc-300 dark:hover:text-white"
            >
              <span>按作者与标签浏览</span>
              <span aria-hidden="true">→</span>
            </RouterLink>
          </section>
          <section
            class="rounded-2xl border border-black/[0.06] bg-white p-3 dark:border-white/10 dark:bg-zinc-900 lg:p-4"
          >
            <h2 class="mb-3 text-sm font-semibold text-zinc-700 dark:text-zinc-200">分类</h2>
            <div class="flex flex-wrap gap-2 lg:flex-col lg:items-start">
              <button
                type="button"
                class="rounded-lg px-2.5 py-1 text-sm transition"
                :class="
                  categoryId === undefined
                    ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                    : 'text-zinc-600 hover:bg-black/5 dark:text-zinc-300 dark:hover:bg-white/10'
                "
                @click="toggleCategory(undefined)"
              >
                全部
              </button>
              <button
                v-for="category in categories"
                :key="category.id"
                type="button"
                class="rounded-lg px-2.5 py-1 text-sm transition"
                :class="
                  categoryId === category.id
                    ? 'bg-zinc-900 text-white dark:bg-white dark:text-zinc-900'
                    : 'text-zinc-600 hover:bg-black/5 dark:text-zinc-300 dark:hover:bg-white/10'
                "
                @click="toggleCategory(category.id)"
              >
                {{ category.name }}
              </button>
            </div>
          </section>

          <section
            v-if="tags.length"
            class="hidden rounded-2xl border border-black/[0.06] bg-white p-3 dark:border-white/10 dark:bg-zinc-900 lg:block lg:p-4"
          >
            <h2 class="mb-3 text-sm font-semibold text-zinc-700 dark:text-zinc-200">
              标签
              <span class="ml-1 font-normal text-zinc-400">{{ tags.length }}</span>
            </h2>
            <!-- 移动端一行横滑，桌面端换行铺开 -->
            <div class="flex gap-1.5 overflow-x-auto pb-1 lg:flex-wrap lg:overflow-visible lg:pb-0">
              <button
                v-for="tag in tags"
                :key="tag.id"
                type="button"
                class="shrink-0 rounded-md px-2 py-1 text-xs transition"
                :class="
                  tagId === tag.id
                    ? 'bg-sky-600 text-white'
                    : 'bg-black/[0.04] text-zinc-600 hover:bg-black/[0.08] dark:bg-white/[0.06] dark:text-zinc-300 dark:hover:bg-white/[0.12]'
                "
                @click="toggleTag(tag.id)"
              >
                #{{ tag.name }}
                <span class="opacity-50">{{ tag.articleCount }}</span>
              </button>
            </div>
          </section>

          <section
            class="hidden rounded-2xl border border-black/[0.06] bg-white p-4 text-xs leading-relaxed lg:block text-zinc-500 dark:border-white/10 dark:bg-zinc-900 dark:text-zinc-400"
          >
            <p>共 <span class="font-semibold text-zinc-800 dark:text-zinc-100">{{ total }}</span> 篇文章</p>
            <p class="mt-1">每页 {{ PAGE_SIZE }} 篇</p>
          </section>
        </aside>
      </div>
    </div>
  </div>
</template>
