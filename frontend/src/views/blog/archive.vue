<script setup lang="ts">
import { onMounted, ref } from 'vue'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import { getBlogStats, getTags } from '@/api/blog'
import type { BlogStats, BlogTag } from '@/types/blog'

/**
 * 文章目录。
 *
 * 为什么不按年份分组：站内 5563 篇里有 5559 篇是从 MySQL 导进来的历史内容，
 * 源表根本没有日期字段，published_at 是 NULL。按年份排就等于给它们编一个日期，
 * 所以这里按「作者」和「标签」索引 —— 这才是这批数据真实的结构。
 */
const stats = ref<BlogStats | null>(null)
const tags = ref<BlogTag[]>([])
const loading = ref(true)
const failed = ref(false)

onMounted(async () => {
  try {
    const [blogStats, tagList] = await Promise.all([getBlogStats(), getTags()])
    stats.value = blogStats
    tags.value = tagList
      .filter((tag) => tag.articleCount > 0)
      .sort((a, b) => b.articleCount - a.articleCount)
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <AuroraBackground>
    <div class="relative z-10 mx-auto w-full max-w-4xl px-4 pb-24 pt-16">
      <RouterLink
        to="/blog"
        class="mb-8 inline-flex items-center gap-1.5 text-sm text-zinc-500 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到文章列表
      </RouterLink>

      <header class="mb-10">
        <h1 class="text-3xl font-bold tracking-tight sm:text-4xl">文章目录</h1>
        <p v-if="stats" class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          共 {{ stats.total }} 篇 · {{ stats.authors.length }} 位作者 · {{ tags.length }} 个标签
        </p>
      </header>

      <div v-if="loading" class="py-20 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="failed" class="py-20 text-center text-sm text-red-500">
        目录加载失败，请刷新重试
      </div>

      <template v-else-if="stats">
        <!-- 按作者 -->
        <section class="mb-12">
          <h2 class="mb-4 flex items-baseline gap-2 text-lg font-semibold">
            按作者
            <span class="text-xs font-normal text-zinc-400">{{ stats.authors.length }} 位</span>
          </h2>
          <div class="flex flex-wrap gap-2">
            <RouterLink
              v-for="author in stats.authors"
              :key="author.name"
              :to="{ path: '/blog', query: { author: author.name } }"
              class="group flex items-center gap-2 rounded-xl border border-black/[0.06] bg-white/60 px-3 py-2 text-sm transition hover:-translate-y-0.5 hover:border-sky-300 hover:shadow-sm dark:border-white/10 dark:bg-white/[0.04] dark:hover:border-sky-500/40"
            >
              <span class="text-zinc-700 group-hover:text-sky-600 dark:text-zinc-200 dark:group-hover:text-sky-400">
                @{{ author.name }}
              </span>
              <span class="text-xs text-zinc-400">{{ author.count }}</span>
            </RouterLink>
          </div>
        </section>

        <!-- 按标签 -->
        <section class="mb-12">
          <h2 class="mb-4 flex items-baseline gap-2 text-lg font-semibold">
            按标签
            <span class="text-xs font-normal text-zinc-400">{{ tags.length }} 个</span>
          </h2>
          <div class="flex flex-wrap gap-1.5">
            <RouterLink
              v-for="tag in tags"
              :key="tag.id"
              :to="{ path: '/blog', query: { tag: String(tag.id) } }"
              class="rounded-md bg-black/[0.04] px-2 py-1 text-xs text-zinc-600 transition hover:bg-sky-100 hover:text-sky-700 dark:bg-white/[0.06] dark:text-zinc-300 dark:hover:bg-sky-500/20 dark:hover:text-sky-300"
            >
              #{{ tag.name }}
              <span class="opacity-50">{{ tag.articleCount }}</span>
            </RouterLink>
          </div>
        </section>

        <!-- 按时间 -->
        <section>
          <h2 class="mb-4 flex items-baseline gap-2 text-lg font-semibold">
            按时间
            <span class="text-xs font-normal text-zinc-400">仅 {{ stats.datedCount }} 篇有发布日期</span>
          </h2>

          <div v-if="stats.years.length" class="flex flex-wrap gap-2">
            <span
              v-for="item in stats.years"
              :key="item.year"
              class="rounded-xl border border-black/[0.06] bg-white/60 px-3 py-2 text-sm dark:border-white/10 dark:bg-white/[0.04]"
            >
              {{ item.year }}
              <span class="ml-1 text-xs text-zinc-400">{{ item.count }}</span>
            </span>
          </div>

          <p class="mt-4 rounded-xl border border-dashed border-zinc-300 p-4 text-xs leading-relaxed text-zinc-500 dark:border-zinc-700 dark:text-zinc-400">
            其余 {{ stats.total - stats.datedCount }} 篇是从旧站点导入的历史内容，源数据没有日期字段，
            所以没有发布时间，也不按年份归档 —— 与其编一个日期，不如如实留空。
          </p>
        </section>
      </template>
    </div>
  </AuroraBackground>
</template>
