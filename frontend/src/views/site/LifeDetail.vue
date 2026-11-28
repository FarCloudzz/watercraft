<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { getLifeMoment } from '@/api/life'
import type { LifeMomentDetail } from '@/types/life'
import { formatDate } from '@/utils/date'

/**
 * 单条生活记录。
 *
 * 正文存的是 Markdown，但这里不渲染成 HTML —— 生活记录通常只有一两句话，
 * 直接按纯文本显示，避免为一句话引入一次渲染请求。
 */
const route = useRoute()

const moment = ref<LifeMomentDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

const id = computed(() => Number(route.params.id))

async function load(target: number) {
  loading.value = true
  notFound.value = false
  moment.value = null
  try {
    moment.value = await getLifeMoment(target)
    document.title = `${moment.value.title ?? '生活记录'} · watercraft`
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
        to="/life"
        class="mb-6 inline-flex items-center gap-1.5 text-sm text-zinc-500 transition hover:text-zinc-800 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到生活记录
      </RouterLink>

      <div v-if="loading" class="py-24 text-center text-sm text-zinc-400">加载中…</div>

      <div v-else-if="notFound" class="py-24 text-center">
        <p class="text-5xl">🌿</p>
        <p class="mt-4 text-lg font-medium">这条记录不存在</p>
        <RouterLink to="/life" class="mt-6 inline-block text-sm underline underline-offset-4">
          返回生活记录
        </RouterLink>
      </div>

      <article v-else-if="moment">
        <header class="mb-6">
          <h1 v-if="moment.title" class="text-2xl font-bold tracking-tight sm:text-3xl">
            {{ moment.title }}
          </h1>
          <div class="mt-2 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-zinc-500 dark:text-zinc-400">
            <time>{{ formatDate(moment.takenAt ?? moment.createdAt) }}</time>
            <span v-if="moment.mood" class="rounded bg-amber-50 px-1.5 py-0.5 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300">
              {{ moment.mood }}
            </span>
            <span v-if="moment.location" class="rounded bg-black/[0.05] px-1.5 py-0.5 dark:bg-white/[0.08]">
              {{ moment.location }}
            </span>
          </div>
        </header>

        <p v-if="moment.contentMd" class="whitespace-pre-line text-[15px] leading-relaxed text-zinc-700 dark:text-zinc-300">
          {{ moment.contentMd }}
        </p>

        <div v-if="moment.images.length" class="mt-6 grid gap-2 sm:grid-cols-2">
          <img
            v-for="(image, index) in moment.images"
            :key="image"
            :src="image"
            :alt="`${moment.title ?? '生活记录'} 第 ${index + 1} 张`"
            loading="lazy"
            decoding="async"
            class="w-full rounded-xl border border-black/[0.06] object-cover dark:border-white/10"
          />
        </div>
      </article>
    </div>
  </div>
</template>
