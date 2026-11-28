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
    class="group flex flex-col overflow-hidden rounded-xl border border-black/[0.08] bg-white shadow-sm transition duration-300 hover:-translate-y-1 hover:shadow-xl sm:rounded-2xl dark:border-white/[0.12] dark:bg-zinc-900"
  >
    <div v-if="article.coverUrl" class="h-20 shrink-0 overflow-hidden lg:h-24">
      <img
        :src="article.coverUrl"
        :alt="article.title"
        :loading="priority ? 'eager' : 'lazy'"
        decoding="async"
        class="h-full w-full object-cover transition-transform duration-700 group-hover:scale-105"
      />
    </div>

    <!-- 高度由内容决定：标题一行还是两行、摘要长短，直接反映在卡片高度上 -->
    <div class="flex flex-col p-3 lg:p-4">
      <div class="mb-1 flex shrink-0 items-center gap-1.5 text-[10px] lg:mb-1.5 lg:gap-2 lg:text-[11px]">
        <span
          v-if="article.isTop"
          class="rounded-full bg-amber-100 px-1.5 py-0.5 font-medium text-amber-700 lg:px-2 dark:bg-amber-500/15 dark:text-amber-300"
        >
          置顶
        </span>
        <!-- 导入的历史内容没有发布日期，用作者署名代替，不编造日期 -->
        <span v-if="article.publishedAt" class="truncate text-zinc-400">
          {{ formatDate(article.publishedAt) }}
        </span>
        <span v-else-if="article.sourceAuthor" class="truncate text-zinc-400">
          @{{ article.sourceAuthor }}
        </span>
      </div>

      <!--
        摘要不能加 flex-1：flex 子项会被 Chrome 块级化（display 变 flow-root），
        -webkit-line-clamp 随之失效。这里只用 shrink-0 + line-clamp。
      -->
      <h2
        class="text-sm font-semibold leading-snug tracking-tight transition-colors group-hover:text-sky-600 lg:text-base dark:group-hover:text-sky-400"
      >
        {{ article.title }}
      </h2>

      <p
        v-if="article.summary"
        class="mt-1.5 line-clamp-3 text-[11px] leading-relaxed text-zinc-500 lg:mt-2 lg:line-clamp-5 lg:text-[13px] dark:text-zinc-400"
      >
        {{ article.summary }}
      </p>
    </div>
  </RouterLink>
</template>
