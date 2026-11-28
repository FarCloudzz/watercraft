<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import { getArticleBySlug } from '@/api/blog'
import type { ArticleDetail } from '@/types/blog'
import { formatDate } from '@/utils/date'

const route = useRoute()

const article = ref<ArticleDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

const slug = computed(() => String(route.params.slug ?? ''))

async function load(target: string) {
  loading.value = true
  notFound.value = false
  article.value = null

  try {
    const detail = await getArticleBySlug(target)
    article.value = detail
    document.title = `${detail.title} · watercraft`
  } catch {
    notFound.value = true
  } finally {
    loading.value = false
  }
}

onMounted(() => load(slug.value))

watch(slug, (next) => {
  if (next) {
    load(next)
    window.scrollTo({ top: 0 })
  }
})
</script>

<template>
  <AuroraBackground>
    <div class="relative z-10 mx-auto w-full max-w-3xl px-4 pb-24 pt-16">
      <RouterLink
        to="/blog"
        class="mb-8 inline-flex items-center gap-1.5 text-sm text-zinc-500 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到文章列表
      </RouterLink>

      <div v-if="loading" class="py-24 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="notFound" class="py-24 text-center">
        <p class="text-5xl">🧭</p>
        <p class="mt-4 text-lg font-medium">这篇文章不存在</p>
        <p class="mt-1 text-sm text-zinc-500">可能是链接过期，或者它还是草稿</p>
        <RouterLink
          to="/blog"
          class="mt-6 inline-block rounded-xl bg-zinc-900 px-4 py-2 text-sm text-white dark:bg-white dark:text-zinc-900"
        >
          返回列表
        </RouterLink>
      </div>

      <article v-else-if="article">
        <header class="mb-10 border-b border-black/[0.06] pb-8 dark:border-white/10">
          <h1 class="text-3xl font-bold leading-tight tracking-tight sm:text-4xl">
            {{ article.title }}
          </h1>

          <div class="mt-4 flex flex-wrap items-center gap-x-3 gap-y-2 text-sm text-zinc-500 dark:text-zinc-400">
            <!-- 导入的历史内容没有发布日，用作者署名代替；两者都没有时不显示分隔点 -->
            <time v-if="article.publishedAt" :datetime="article.publishedAt">
              {{ formatDate(article.publishedAt) }}
            </time>
            <span v-else-if="article.sourceAuthor">@{{ article.sourceAuthor }}</span>
            <span v-if="article.publishedAt || article.sourceAuthor" aria-hidden="true">·</span>
            <span>{{ article.viewCount }} 阅读</span>
          </div>

          <div v-if="article.tags.length" class="mt-4 flex flex-wrap gap-2">
            <span
              v-for="tag in article.tags"
              :key="tag.id"
              class="rounded-md bg-black/[0.05] px-2 py-0.5 text-xs text-zinc-500 dark:bg-white/[0.08] dark:text-zinc-400"
            >
              #{{ tag.name }}
            </span>
          </div>
        </header>

        <!--
          contentHtml 由后端渲染并经过 jsoup 白名单消毒（剥 script/事件属性/危险协议），
          所以这里可以直接 v-html。
        -->
        <div class="article-content" v-html="article.contentHtml" />

        <footer class="mt-16 border-t border-black/[0.06] pt-6 dark:border-white/10">
          <!-- 导入的历史内容必须保留署名与出处 -->
          <div
            v-if="article.sourceAuthor || article.sourceUrl"
            class="mb-6 rounded-xl border border-black/[0.06] bg-black/[0.02] p-4 text-sm dark:border-white/10 dark:bg-white/[0.03]"
          >
            <p class="text-zinc-500 dark:text-zinc-400">
              本文
              <span v-if="article.sourceAuthor">作者为 @{{ article.sourceAuthor }}</span>
              <span v-if="article.sourceUrl" class="whitespace-nowrap">
                ，<a
                  :href="article.sourceUrl"
                  target="_blank"
                  rel="noreferrer noopener"
                  class="text-sky-600 underline underline-offset-2 dark:text-sky-400"
                >查看原文</a>
              </span>
            </p>
            <p class="mt-1 text-xs text-zinc-400">
              本站仅作存档整理，版权归原作者所有
            </p>
          </div>

          <RouterLink
            to="/blog"
            class="text-sm text-zinc-500 underline underline-offset-4 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
          >
            ← 回到文章列表
          </RouterLink>
        </footer>
      </article>
    </div>
  </AuroraBackground>
</template>
