<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getLifeMoments } from '@/api/life'
import type { LifeMomentSummary } from '@/types/life'
import { formatDate } from '@/utils/date'

/**
 * 生活记录。
 *
 * 一条记录 = 一个时间 + 一个地点 + 几句话 + 几张图。
 * 数据来自 `life_moment`，后台可编辑；图片目前填的是 URL（还没有上传功能）。
 */
const PAGE_SIZE = 20

const moments = ref<LifeMomentSummary[]>([])
const loading = ref(true)
const loadingMore = ref(false)
const errorMessage = ref('')
const total = ref(0)
const pageNum = ref(1)

const hasMore = computed(() => moments.value.length < total.value)

async function load(append = false) {
  if (append) loadingMore.value = true
  else loading.value = true
  if (!append) errorMessage.value = ''

  try {
    const target = append ? pageNum.value + 1 : 1
    const result = await getLifeMoments({ pageNum: target, pageSize: PAGE_SIZE })
    moments.value = append ? [...moments.value, ...result.list] : result.list
    total.value = result.total
    pageNum.value = target
  } catch {
    if (!append) {
      errorMessage.value = '生活记录加载失败，请稍后重试'
      moments.value = []
    }
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/** 发生时间优先，没有就用创建时间 —— 和后端排序口径一致 */
function displayDate(moment: LifeMomentSummary) {
  return formatDate(moment.takenAt ?? moment.createdAt)
}

onMounted(() => load())
</script>

<template>
  <div>
    <div class="mx-auto w-full max-w-3xl px-3 pb-16 pt-6 lg:px-4">
      <header class="mb-8">
        <h1 class="text-2xl font-bold tracking-tight sm:text-3xl">生活记录</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          一些没有主题的碎片：去哪儿、吃了什么、当天什么心情。
        </p>
      </header>

      <div v-if="loading" class="py-20 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="errorMessage" class="py-20 text-center">
        <p class="text-sm text-red-500">{{ errorMessage }}</p>
        <button type="button" class="mt-3 text-sm underline" @click="load()">重试</button>
      </div>

      <div v-else-if="moments.length === 0" class="py-20 text-center">
        <p class="text-4xl">🌿</p>
        <p class="mt-3 text-sm text-zinc-500">还没有记录</p>
      </div>

      <ol v-else class="relative space-y-6 border-l border-black/[0.08] pl-5 dark:border-white/10">
        <li v-for="moment in moments" :key="moment.id" class="relative">
          <!-- 时间轴上的点 -->
          <span
            class="absolute -left-[1.42rem] top-2 size-2 rounded-full bg-sky-500 ring-4 ring-zinc-50 dark:ring-zinc-950"
            aria-hidden="true"
          />

          <article
            class="overflow-hidden rounded-xl border border-black/[0.08] bg-white shadow-sm dark:border-white/10 dark:bg-zinc-900"
          >
            <div class="flex flex-wrap items-center gap-x-2 gap-y-1 px-3.5 pt-3 text-xs text-zinc-400 lg:px-4">
              <time class="font-medium text-zinc-500 dark:text-zinc-400">{{ displayDate(moment) }}</time>
              <span v-if="moment.mood" class="rounded bg-amber-50 px-1.5 py-0.5 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300">
                {{ moment.mood }}
              </span>
              <span v-if="moment.location" class="rounded bg-black/[0.05] px-1.5 py-0.5 dark:bg-white/[0.08]">
                {{ moment.location }}
              </span>
              <span v-if="moment.imageCount > 1" class="ml-auto">{{ moment.imageCount }} 张图</span>
            </div>

            <h2 v-if="moment.title" class="px-3.5 pt-2 text-base font-semibold lg:px-4">
              {{ moment.title }}
            </h2>

            <div v-if="moment.coverUrl" class="mt-2.5">
              <RouterLink :to="`/life/${moment.id}`">
                <img
                  :src="moment.coverUrl"
                  :alt="moment.title ?? '生活记录'"
                  loading="lazy"
                  decoding="async"
                  class="max-h-[420px] w-full object-cover"
                />
              </RouterLink>
            </div>

            <div class="px-3.5 pb-3.5 pt-2.5 lg:px-4">
              <RouterLink
                :to="`/life/${moment.id}`"
                class="text-sm text-sky-600 underline-offset-4 hover:underline dark:text-sky-400"
              >
                查看这条记录 →
              </RouterLink>
            </div>
          </article>
        </li>
      </ol>

      <div v-if="!loading && hasMore" class="mt-6 text-center">
        <button
          type="button"
          :disabled="loadingMore"
          class="rounded-xl border border-black/[0.1] px-4 py-2 text-sm text-zinc-600 transition hover:bg-black/[0.03] disabled:opacity-50 dark:border-white/15 dark:text-zinc-300 dark:hover:bg-white/[0.06]"
          @click="load(true)"
        >
          {{ loadingMore ? '加载中…' : '加载更早的记录' }}
        </button>
      </div>

      <p v-if="!loading && moments.length > 0 && !hasMore" class="mt-6 text-center text-xs text-zinc-400">
        共 {{ total }} 条记录
      </p>
    </div>
  </div>
</template>
