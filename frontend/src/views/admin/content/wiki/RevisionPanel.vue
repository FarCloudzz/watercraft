<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getWikiRevision, getWikiRevisions } from '@/api/wiki'
import { BizError } from '@/api/http'
import type { WikiRevision } from '@/types/wiki'

/**
 * 词条历史版本面板（抽屉内容）。
 *
 * 只做两件事：列版本、看某一版的正文。**恢复**交给父组件——
 * 把这一版的内容塞回编辑器，人确认后再保存，这样恢复本身也会留下一条新版本，
 * 不会出现"点一下就把历史抹掉"的操作。
 */
const props = defineProps<{
  entryId: number
  /** 父组件保存后 +1，用来触发重新拉取 */
  refreshKey: number
}>()

const emit = defineEmits<{
  restore: [payload: { contentMd: string; remark: string }]
}>()

const revisions = ref<WikiRevision[]>([])
const loading = ref(false)
const activeId = ref<number | null>(null)
const previewHtml = ref('')
const previewLoading = ref(false)

async function load() {
  if (!props.entryId) return
  loading.value = true
  try {
    revisions.value = await getWikiRevisions(props.entryId)
    activeId.value = null
    previewHtml.value = ''
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '历史版本加载失败')
  } finally {
    loading.value = false
  }
}

async function view(revision: WikiRevision) {
  activeId.value = revision.id
  previewLoading.value = true
  try {
    const detail = await getWikiRevision(revision.id)
    previewHtml.value = detail.contentHtml
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '版本内容加载失败')
  } finally {
    previewLoading.value = false
  }
}

async function restore(revision: WikiRevision) {
  try {
    const detail = await getWikiRevision(revision.id)
    emit('restore', {
      contentMd: detail.contentMd,
      remark: `恢复到 v${revision.version}`,
    })
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '读取该版本失败')
  }
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

watch(() => [props.entryId, props.refreshKey], load, { immediate: true })
</script>

<template>
  <div v-loading="loading" class="space-y-2">
    <p v-if="revisions.length === 0" class="py-10 text-center text-sm text-zinc-400">
      还没有历史版本
    </p>

    <div
      v-for="revision in revisions"
      :key="revision.id"
      class="rounded-lg border p-2.5 transition"
      :class="
        activeId === revision.id
          ? 'border-sky-400 bg-sky-50/60 dark:border-sky-500 dark:bg-sky-500/10'
          : 'border-zinc-200 hover:border-zinc-300 dark:border-zinc-800'
      "
    >
      <div class="flex items-center gap-2">
        <el-tag size="small" effect="plain">v{{ revision.version }}</el-tag>
        <span class="text-xs text-zinc-500">{{ formatTime(revision.createdAt) }}</span>
        <div class="ml-auto flex gap-1">
          <el-button link type="primary" size="small" @click="view(revision)">查看</el-button>
          <el-button link type="warning" size="small" @click="restore(revision)">恢复</el-button>
        </div>
      </div>
      <p v-if="revision.remark" class="mt-1 text-xs text-zinc-500">{{ revision.remark }}</p>
    </div>

    <div v-if="activeId" class="mt-3 rounded-lg border border-zinc-200 dark:border-zinc-800">
      <div class="border-b border-zinc-200 px-2.5 py-1.5 text-xs text-zinc-500 dark:border-zinc-800">
        该版本正文
      </div>
      <div class="max-h-[45vh] overflow-y-auto p-3">
        <div v-if="previewLoading" class="py-6 text-center text-xs text-zinc-400">加载中…</div>
        <!-- contentHtml 由后端渲染并消毒，可直接 v-html -->
        <div v-else class="article-content text-sm" v-html="previewHtml" />
      </div>
    </div>
  </div>
</template>
