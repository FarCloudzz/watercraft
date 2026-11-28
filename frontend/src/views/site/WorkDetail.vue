<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getWork } from '@/api/work'
import type { WorkDetail } from '@/types/work'

/** 作品详情：正文由后端渲染成 HTML，这里只负责排版与两个外链 */
const route = useRoute()

const work = ref<WorkDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

const id = computed(() => Number(route.params.id))

async function load(target: number) {
  loading.value = true
  notFound.value = false
  work.value = null
  try {
    work.value = await getWork(target)
    document.title = `${work.value.title} · watercraft`
  } catch {
    notFound.value = true
  } finally {
    loading.value = false
  }
}

onMounted(() => load(id.value))
watch(id, (next) => {
  if (next) load(next)
})
</script>

<template>
  <div class="min-h-full bg-white select-text dark:bg-zinc-950">
    <div class="mx-auto w-full max-w-3xl px-3 pb-16 pt-4 lg:px-4">
      <RouterLink
        to="/works"
        class="mb-6 inline-flex items-center gap-1.5 text-sm text-zinc-500 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到作品
      </RouterLink>

      <div v-if="loading" class="py-24 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="notFound" class="py-24 text-center">
        <p class="text-5xl">🧩</p>
        <p class="mt-4 text-lg font-medium">这个作品不存在</p>
        <RouterLink to="/works" class="mt-6 inline-block text-sm underline underline-offset-4">
          返回作品
        </RouterLink>
      </div>

      <article v-else-if="work">
        <header class="mb-6">
          <h1 class="text-2xl font-bold tracking-tight sm:text-3xl">{{ work.title }}</h1>
          <p v-if="work.summary" class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
            {{ work.summary }}
          </p>

          <div class="mt-3 flex flex-wrap items-center gap-2">
            <span
              v-for="tech in work.tech"
              :key="tech"
              class="rounded bg-black/[0.05] px-2 py-0.5 text-xs text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300"
            >
              {{ tech }}
            </span>
          </div>

          <div class="mt-3 flex items-center gap-3 text-sm">
            <a
              v-if="work.repoUrl"
              :href="work.repoUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="text-zinc-600 underline underline-offset-4 hover:text-zinc-900 dark:text-zinc-300 dark:hover:text-white"
            >
              查看仓库
            </a>
            <a
              v-if="work.demoUrl"
              :href="work.demoUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="text-sky-600 underline underline-offset-4 hover:text-sky-700 dark:text-sky-400"
            >
              打开演示 →
            </a>
          </div>
        </header>

        <img
          v-if="work.coverUrl"
          :src="work.coverUrl"
          :alt="work.title"
          class="mb-6 w-full rounded-xl border border-black/[0.06] object-cover dark:border-white/10"
        />

        <!-- contentHtml 由后端渲染并经 jsoup 白名单消毒，可直接 v-html -->
        <div class="article-content" v-html="work.contentHtml" />
      </article>
    </div>
  </div>
</template>
