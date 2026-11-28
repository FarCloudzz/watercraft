<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getLifeMoments, createLifeMoment } from '@/api/life'
import { uploadImage } from '@/api/file'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import type { LifeMomentSummary } from '@/types/life'
import { formatDate } from '@/utils/date'

/**
 * 生活记录。
 *
 * 一条记录 = 一个时间 + 一个地点 + 几句话 + 几张图。
 * 数据来自 `life_moment`，后台可编辑。
 *
 * 页面上还有一个「记录一下」的快捷发布入口，**只对超级管理员（role=admin）显示**。
 * 这里刻意不引 Element Plus：它是前台页面，不能让访客为一个管理功能多下载一套组件库。
 */
const PAGE_SIZE = 20

const auth = useAuthStore()

const moments = ref<LifeMomentSummary[]>([])
const loading = ref(true)
const loadingMore = ref(false)
const errorMessage = ref('')
const total = ref(0)
const pageNum = ref(1)

const hasMore = computed(() => moments.value.length < total.value)
/** 只有最高管理员看到发布入口 */
const canPublish = computed(() => auth.isAdmin)

// ---------------------------------------------------------------- 列表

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

// ---------------------------------------------------------------- 快捷发布

const showEditor = ref(false)
const submitting = ref(false)
const uploadError = ref('')

const draft = ref({
  title: '',
  contentMd: '',
  mood: '',
  location: '',
  takenAt: '',
  images: [] as string[],
})

function openEditor() {
  draft.value = { title: '', contentMd: '', mood: '', location: '', takenAt: '', images: [] }
  uploadError.value = ''
  showEditor.value = true
}

function closeEditor() {
  if (submitting.value) return
  showEditor.value = false
}

async function handleFiles(event: Event) {
  const input = event.target as HTMLInputElement
  const files = input.files
  if (!files || files.length === 0) return
  uploadError.value = ''
  try {
    for (const file of Array.from(files)) {
      const result = await uploadImage(file)
      draft.value.images.push(result.url)
    }
  } catch (error) {
    uploadError.value = error instanceof BizError ? error.message : '图片上传失败'
  } finally {
    input.value = ''
  }
}

function removeImage(index: number) {
  draft.value.images.splice(index, 1)
}

async function submit() {
  if (!draft.value.contentMd.trim() && draft.value.images.length === 0) {
    uploadError.value = '至少写点什么，或者放一张图'
    return
  }
  submitting.value = true
  uploadError.value = ''
  try {
    await createLifeMoment({
      title: draft.value.title.trim() || null,
      contentMd: draft.value.contentMd,
      images: draft.value.images,
      mood: draft.value.mood.trim() || null,
      location: draft.value.location.trim() || null,
      // datetime-local 给的是本地时间，没有时区后缀
      takenAt: draft.value.takenAt ? `${draft.value.takenAt}:00+08:00` : null,
    })
    showEditor.value = false
    await load()
  } catch (error) {
    uploadError.value = error instanceof BizError ? error.message : '发布失败'
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  load()
  // 站点页默认不探测登录态（免得多一条 401），但这里要知道是不是管理员
  if (!auth.initialized) await auth.init()
})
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

    <!-- 快捷发布：只有超级管理员看得到 -->
    <template v-if="canPublish">
      <button
        type="button"
        class="fixed bottom-6 right-6 z-40 flex items-center gap-1.5 rounded-full bg-zinc-900 px-4 py-2.5 text-sm font-medium text-white shadow-lg transition hover:bg-zinc-700 dark:bg-white dark:text-zinc-900 dark:hover:bg-zinc-200"
        @click="openEditor"
      >
        <span class="text-base leading-none">＋</span>
        记录一下
      </button>

      <div
        v-if="showEditor"
        class="fixed inset-0 z-50 flex items-end justify-center bg-black/40 p-0 backdrop-blur-sm sm:items-center sm:p-4"
        @click.self="closeEditor"
      >
        <div class="w-full max-w-lg rounded-t-2xl bg-white p-4 shadow-2xl sm:rounded-2xl dark:bg-zinc-900">
          <div class="mb-3 flex items-center">
            <h2 class="text-base font-semibold">记录一下</h2>
            <button type="button" class="ml-auto text-sm text-zinc-400 hover:text-zinc-600" @click="closeEditor">
              取消
            </button>
          </div>

          <div class="space-y-2.5">
            <input
              v-model="draft.title"
              placeholder="标题（可空）"
              maxlength="200"
              class="w-full rounded-lg border border-black/10 bg-transparent px-3 py-2 text-sm outline-none focus:border-sky-400 dark:border-white/15"
            />

            <div class="grid grid-cols-2 gap-2">
              <input
                v-model="draft.takenAt"
                type="datetime-local"
                class="w-full rounded-lg border border-black/10 bg-transparent px-3 py-2 text-sm outline-none focus:border-sky-400 dark:border-white/15"
              />
              <input
                v-model="draft.mood"
                placeholder="心情"
                maxlength="32"
                class="w-full rounded-lg border border-black/10 bg-transparent px-3 py-2 text-sm outline-none focus:border-sky-400 dark:border-white/15"
              />
            </div>

            <input
              v-model="draft.location"
              placeholder="地点"
              maxlength="128"
              class="w-full rounded-lg border border-black/10 bg-transparent px-3 py-2 text-sm outline-none focus:border-sky-400 dark:border-white/15"
            />

            <textarea
              v-model="draft.contentMd"
              rows="4"
              placeholder="今天发生了什么…"
              class="w-full resize-y rounded-lg border border-black/10 bg-transparent px-3 py-2 text-sm leading-relaxed outline-none focus:border-sky-400 dark:border-white/15"
            />

            <div class="flex flex-wrap items-center gap-2">
              <label
                class="cursor-pointer rounded-lg border border-dashed border-black/15 px-3 py-1.5 text-xs text-zinc-500 transition hover:border-zinc-400 dark:border-white/20 dark:text-zinc-400"
              >
                添加图片
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/webp,image/gif,image/avif"
                  multiple
                  class="hidden"
                  @change="handleFiles"
                />
              </label>
              <span v-if="draft.images.length" class="text-xs text-zinc-400">{{ draft.images.length }} 张</span>
            </div>

            <div v-if="draft.images.length" class="flex flex-wrap gap-2">
              <div
                v-for="(url, index) in draft.images"
                :key="url"
                class="group relative size-16 overflow-hidden rounded-lg border border-black/10 dark:border-white/15"
              >
                <img :src="url" alt="" class="h-full w-full object-cover" />
                <button
                  type="button"
                  class="absolute inset-0 flex items-center justify-center bg-black/50 text-[11px] text-white opacity-0 transition group-hover:opacity-100"
                  @click="removeImage(index)"
                >
                  移除
                </button>
              </div>
            </div>

            <p v-if="uploadError" class="text-xs text-red-500">{{ uploadError }}</p>
          </div>

          <div class="mt-4 flex justify-end gap-2">
            <button
              type="button"
              class="rounded-lg px-3 py-2 text-sm text-zinc-500 hover:bg-black/[0.04] dark:hover:bg-white/[0.06]"
              @click="closeEditor"
            >
              取消
            </button>
            <button
              type="button"
              :disabled="submitting"
              class="rounded-lg bg-zinc-900 px-4 py-2 text-sm font-medium text-white transition hover:bg-zinc-700 disabled:opacity-60 dark:bg-white dark:text-zinc-900"
              @click="submit"
            >
              {{ submitting ? '发布中…' : '发布' }}
            </button>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>
