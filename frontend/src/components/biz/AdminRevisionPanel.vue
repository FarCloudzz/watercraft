<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { getArticleRevision, getArticleRevisions } from '@/api/blog'
import { getWikiRevision, getWikiRevisions } from '@/api/wiki'
import { BizError } from '@/api/http'

/**
 * 历史版本面板（后台文章 / 词条共用）。
 *
 * 两边的接口形状不一样（文章的历史多存了标题和摘要），这里用一层适配抹平：
 *   - `kind` 决定调哪组接口
 *   - 对外只暴露 `{ title, summary, contentMd, remark }`
 *
 * **恢复**不直接写库：把内容交给父组件回填编辑器，人确认后再保存，
 * 这样恢复本身也会留下一条新版本，不会一点就把历史抹掉。
 */
type RevisionRow = {
  id: number
  version: number
  title?: string | null
  remark: string | null
  createdAt: string
}

type RevisionDetail = {
  title?: string | null
  summary?: string | null
  contentMd: string
  contentHtml: string
}

const props = defineProps<{
  kind: 'article' | 'wiki'
  targetId: number
  /** 父组件保存后 +1，用来触发重新拉取 */
  refreshKey: number
}>()

const emit = defineEmits<{
  restore: [payload: { title?: string | null; summary?: string | null; contentMd: string; remark: string }]
}>()

const revisions = ref<RevisionRow[]>([])
const loading = ref(false)
const activeId = ref<number | null>(null)
const previewHtml = ref('')
const previewLoading = ref(false)

async function fetchRevisions(): Promise<RevisionRow[]> {
  if (props.kind === 'article') {
    const rows = await getArticleRevisions(props.targetId)
    return rows.map((row) => ({
      id: row.id,
      version: row.version,
      title: row.title,
      remark: row.remark,
      createdAt: row.createdAt,
    }))
  }
  const rows = await getWikiRevisions(props.targetId)
  return rows.map((row) => ({
    id: row.id,
    version: row.version,
    remark: row.remark,
    createdAt: row.createdAt,
  }))
}

async function fetchDetail(id: number): Promise<RevisionDetail> {
  if (props.kind === 'article') {
    const detail = await getArticleRevision(id)
    return {
      title: detail.title,
      summary: detail.summary,
      contentMd: detail.contentMd,
      contentHtml: detail.contentHtml,
    }
  }
  const detail = await getWikiRevision(id)
  return { contentMd: detail.contentMd, contentHtml: detail.contentHtml }
}

async function load() {
  if (!props.targetId) return
  loading.value = true
  try {
    revisions.value = await fetchRevisions()
    activeId.value = null
    previewHtml.value = ''
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '历史版本加载失败')
  } finally {
    loading.value = false
  }
}

async function view(revision: RevisionRow) {
  activeId.value = revision.id
  previewLoading.value = true
  try {
    const detail = await fetchDetail(revision.id)
    previewHtml.value = detail.contentHtml
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '版本内容加载失败')
  } finally {
    previewLoading.value = false
  }
}

async function restore(revision: RevisionRow) {
  try {
    const detail = await fetchDetail(revision.id)
    emit('restore', {
      title: detail.title,
      summary: detail.summary,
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

watch(() => [props.targetId, props.refreshKey], load, { immediate: true })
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
      <p v-if="revision.title" class="mt-1 truncate text-xs text-zinc-700 dark:text-zinc-300">
        {{ revision.title }}
      </p>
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
