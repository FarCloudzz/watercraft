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
    class="group flex h-[150px] flex-col overflow-hidden rounded-xl border border-black/[0.08] bg-white shadow-sm transition duration-300 hover:-translate-y-1 hover:shadow-xl sm:rounded-2xl lg:h-[200px] dark:border-white/[0.12] dark:bg-zinc-900"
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

    <!-- 移动端每行两张，卡片更窄：内边距、字号、行距都收紧一档 -->
    <div class="flex min-h-0 flex-1 flex-col p-3 lg:p-5">
      <div class="mb-1 flex shrink-0 items-center gap-1.5 text-[10px] lg:mb-2 lg:gap-2 lg:text-[11px]">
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

      <!-- 标题固定两行、摘要固定两行 —— 卡片高度恒定，每页高度一致，分页器不会跳 -->
      <h2
        class="line-clamp-2 shrink-0 text-sm font-semibold leading-snug tracking-tight transition-colors group-hover:text-sky-600 lg:text-lg dark:group-hover:text-sky-400"
      >
        {{ article.title }}
      </h2>

      <!--
        摘要不能加 flex-1：flex 子项会被 Chrome 块级化（计算的 display 变成 flow-root），
        -webkit-line-clamp 随之失效，摘要就会溢出卡片。这里用后面的空 div 撑开剩余空间。
      -->
      <p
        v-if="article.summary"
        class="mt-1.5 line-clamp-2 shrink-0 text-[11px] leading-relaxed text-zinc-500 lg:mt-2 lg:text-sm dark:text-zinc-400"
      >
        {{ article.summary }}
      </p>

      <div class="min-h-0 flex-1" />

      <div class="flex shrink-0 items-center gap-1.5 pt-2 text-[10px] text-zinc-400 lg:gap-2 lg:pt-3 lg:text-xs">
        <span class="truncate">{{ article.viewCount }} 阅读</span>
        <span aria-hidden="true">·</span>
        <span class="truncate transition-colors group-hover:text-zinc-600 dark:group-hover:text-zinc-300">
          阅读全文 →
        </span>
      </div>
    </div>
  </RouterLink>
</template>
