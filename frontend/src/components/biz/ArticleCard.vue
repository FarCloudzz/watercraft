<script setup lang="ts">
import { formatDate } from '@/utils/date'
import type { ArticleSummary } from '@/types/blog'

defineProps<{
  article: ArticleSummary
  /** 列表里第一项会被当成 LCP 候选，封面用 eager 加载 */
  priority?: boolean
}>()
</script>

<template>
  <RouterLink
    :to="{ name: 'blogDetail', params: { slug: article.slug } }"
    class="group flex flex-col overflow-hidden rounded-2xl border border-black/[0.08] bg-white/70 shadow-sm backdrop-blur transition duration-300 hover:-translate-y-1 hover:shadow-xl dark:border-white/[0.12] dark:bg-zinc-900/70"
  >
    <div v-if="article.coverUrl" class="aspect-[16/9] overflow-hidden">
      <img
        :src="article.coverUrl"
        :alt="article.title"
        :loading="priority ? 'eager' : 'lazy'"
        decoding="async"
        class="h-full w-full object-cover transition-transform duration-700 group-hover:scale-105"
      />
    </div>

    <div class="flex flex-1 flex-col p-5">
      <div class="mb-2 flex items-center gap-2 text-[11px]">
        <span
          v-if="article.isTop"
          class="rounded-full bg-amber-100 px-2 py-0.5 font-medium text-amber-700 dark:bg-amber-500/15 dark:text-amber-300"
        >
          置顶
        </span>
        <!-- 导入的历史内容没有发布日期，用作者署名代替，不编造日期 -->
        <span v-if="article.publishedAt" class="text-zinc-400">
          {{ formatDate(article.publishedAt) }}
        </span>
        <span v-else-if="article.sourceAuthor" class="text-zinc-400">
          @{{ article.sourceAuthor }}
        </span>
      </div>

      <h2
        class="text-lg font-semibold leading-snug tracking-tight transition-colors group-hover:text-sky-600 dark:group-hover:text-sky-400"
      >
        {{ article.title }}
      </h2>

      <p
        v-if="article.summary"
        class="mt-2 line-clamp-2 flex-1 text-sm leading-relaxed text-zinc-500 dark:text-zinc-400"
      >
        {{ article.summary }}
      </p>

      <div class="mt-auto flex items-center gap-2 pt-4 text-xs text-zinc-400">
        <span>{{ article.viewCount }} 阅读</span>
        <span aria-hidden="true">·</span>
        <span class="transition-colors group-hover:text-zinc-600 dark:group-hover:text-zinc-300">
          阅读全文 →
        </span>
      </div>
    </div>
  </RouterLink>
</template>
