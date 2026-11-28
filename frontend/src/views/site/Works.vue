<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getWorks } from '@/api/work'
import type { WorkSummary } from '@/types/work'

/**
 * 作品列表。
 *
 * 作品是"简历上的东西"，所以不显示时间、不显示阅读量，
 * 只给：封面、标题、简介、技术栈，以及仓库 / 演示两个去处。
 */
const works = ref<WorkSummary[]>([])
const loading = ref(true)
const errorMessage = ref('')

async function load() {
  loading.value = true
  errorMessage.value = ''
  try {
    const result = await getWorks({ pageNum: 1, pageSize: 50 })
    works.value = result.list
  } catch {
    errorMessage.value = '作品加载失败，请稍后重试'
    works.value = []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="mx-auto w-full max-w-5xl px-3 pb-16 pt-6 lg:px-4">
      <header class="mb-8">
        <h1 class="text-2xl font-bold tracking-tight sm:text-3xl">作品</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          做过的东西。能开源的放在仓库里，能访问的给个演示地址。
        </p>
      </header>

      <div v-if="loading" class="py-20 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="errorMessage" class="py-20 text-center">
        <p class="text-sm text-red-500">{{ errorMessage }}</p>
        <button type="button" class="mt-3 text-sm underline" @click="load">重试</button>
      </div>

      <div v-else-if="works.length === 0" class="py-20 text-center">
        <p class="text-4xl">🛠️</p>
        <p class="mt-3 text-sm text-zinc-500">还没有作品</p>
      </div>

      <div v-else class="grid gap-3 sm:grid-cols-2">
        <article
          v-for="work in works"
          :key="work.id"
          class="group flex flex-col overflow-hidden rounded-xl border border-black/[0.08] bg-white shadow-sm transition hover:-translate-y-0.5 hover:shadow-lg dark:border-white/10 dark:bg-zinc-900"
        >
          <RouterLink :to="`/works/${work.id}`" class="block">
            <div v-if="work.coverUrl" class="h-40 overflow-hidden">
              <img
                :src="work.coverUrl"
                :alt="work.title"
                loading="lazy"
                decoding="async"
                class="h-full w-full object-cover transition-transform duration-700 group-hover:scale-105"
              />
            </div>
            <div v-else class="flex h-40 items-center justify-center bg-zinc-100 text-4xl dark:bg-zinc-800">
              🧩
            </div>
          </RouterLink>

          <div class="flex flex-1 flex-col p-3.5 lg:p-4">
            <RouterLink
              :to="`/works/${work.id}`"
              class="text-base font-semibold transition-colors hover:text-sky-600 dark:hover:text-sky-400"
            >
              {{ work.title }}
            </RouterLink>

            <p v-if="work.summary" class="mt-1.5 line-clamp-2 text-sm leading-relaxed text-zinc-500 dark:text-zinc-400">
              {{ work.summary }}
            </p>

            <div v-if="work.tech.length" class="mt-2.5 flex flex-wrap gap-1">
              <span
                v-for="tech in work.tech"
                :key="tech"
                class="rounded bg-black/[0.05] px-1.5 py-0.5 text-[11px] text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300"
              >
                {{ tech }}
              </span>
            </div>

            <div class="mt-3 flex items-center gap-3 text-xs">
              <a
                v-if="work.repoUrl"
                :href="work.repoUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="text-zinc-500 underline-offset-4 hover:text-zinc-800 hover:underline dark:text-zinc-400 dark:hover:text-white"
              >
                仓库
              </a>
              <a
                v-if="work.demoUrl"
                :href="work.demoUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="text-sky-600 underline-offset-4 hover:underline dark:text-sky-400"
              >
                演示 →
              </a>
            </div>
          </div>
        </article>
      </div>
    </div>
  </div>
</template>
