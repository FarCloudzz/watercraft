<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createArticle,
  getArticleById,
  getCategoriesFlat,
  getTags,
  previewMarkdown,
  updateArticle,
} from '@/api/blog'
import { BizError } from '@/api/http'
import AdminRevisionPanel from '@/components/biz/AdminRevisionPanel.vue'
import ImageUploader from '@/components/biz/ImageUploader.vue'
import type { ArticlePayload, BlogCategory, BlogTag } from '@/types/blog'

const route = useRoute()
const router = useRouter()

/** 新建页走 /admin/content/article/new，没有 id */
const editingId = computed(() => {
  const raw = route.params.id
  const parsed = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null
})
const isEditing = computed(() => editingId.value !== null)

const loading = ref(false)
const saving = ref(false)
const categories = ref<BlogCategory[]>([])
const tags = ref<BlogTag[]>([])
const dirty = ref(false)
const showRevisions = ref(false)
const revisionRefresh = ref(0)

const form = reactive({
  title: '',
  slug: '',
  summary: '',
  coverUrl: '',
  contentMd: '',
  categoryId: undefined as number | undefined,
  tagIds: [] as number[],
  status: 0,
  isTop: false,
  version: 0,
  sourceAuthor: null as string | null,
  sourceUrl: null as string | null,
  remark: '',
})

// ---------------------------------------------------------------- 预览
const previewHtml = ref('')
const previewLoading = ref(false)
let previewTimer: ReturnType<typeof setTimeout> | undefined

/**
 * 预览走服务端渲染，和最终发布用的是同一套规则 —— 前端再实现一份 markdown 解析
 * 迟早会和后端的输出不一致。
 */
function schedulePreview() {
  if (previewTimer) clearTimeout(previewTimer)
  previewTimer = setTimeout(async () => {
    if (!form.contentMd.trim()) {
      previewHtml.value = ''
      return
    }
    previewLoading.value = true
    try {
      previewHtml.value = await previewMarkdown(form.contentMd)
    } catch {
      // 预览失败不打断编辑
    } finally {
      previewLoading.value = false
    }
  }, 400)
}

onBeforeUnmount(() => {
  if (previewTimer) clearTimeout(previewTimer)
})

// ---------------------------------------------------------------- 加载

async function load() {
  loading.value = true
  try {
    const [cats, tagList] = await Promise.all([getCategoriesFlat(), getTags()])
    categories.value = cats
    tags.value = tagList

    if (editingId.value) {
      const detail = await getArticleById(editingId.value)
      form.title = detail.title
      form.slug = detail.slug
      form.summary = detail.summary ?? ''
    form.coverUrl = detail.coverUrl ?? ''
      form.contentMd = detail.contentMd
      form.categoryId = detail.categoryId ?? undefined
      form.tagIds = detail.tags.map((tag) => tag.id)
      form.status = detail.status
      form.isTop = detail.isTop
      form.version = detail.version
      form.sourceAuthor = detail.sourceAuthor
      form.sourceUrl = detail.sourceUrl
      schedulePreview()
    }
    dirty.value = false
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '文章加载失败')
  } finally {
    loading.value = false
  }
}

// ---------------------------------------------------------------- 保存

function buildPayload(status: number): ArticlePayload {
  return {
    title: form.title.trim(),
    slug: form.slug.trim() || undefined,
    summary: form.summary.trim() || null,
    coverUrl: form.coverUrl.trim() || null,
    contentMd: form.contentMd,
    categoryId: form.categoryId ?? null,
    status,
    isTop: form.isTop,
    tagIds: form.tagIds,
    version: form.version,
    sourceAuthor: form.sourceAuthor,
    sourceUrl: form.sourceUrl,
    remark: form.remark.trim() || null,
  }
}

async function save(nextStatus?: number) {
  if (!form.title.trim()) {
    ElMessage.warning('标题不能为空')
    return
  }

  const status = nextStatus ?? form.status
  saving.value = true
  try {
    if (isEditing.value && editingId.value) {
      await updateArticle(editingId.value, buildPayload(status))
      form.status = status
      // 版本号会变，重新拉一次，否则下一次保存会 409
      const detail = await getArticleById(editingId.value)
      form.version = detail.version
      form.remark = ''
      revisionRefresh.value += 1
      dirty.value = false
      ElMessage.success('已保存')
    } else {
      const newId = await createArticle(buildPayload(status))
      ElMessage.success('已创建')
      dirty.value = false
      await router.replace(`/admin/content/article/${newId}`)
      return
    }
    dirty.value = false
  } catch (error) {
    if (error instanceof BizError && error.code === 409) {
      ElMessage.error('保存冲突：这篇文章已被其他窗口修改，请刷新页面后重试')
      return
    }
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

/** 正文变化时刷新预览 */
watch(
  () => form.contentMd,
  () => {
    dirty.value = true
    schedulePreview()
  },
)

watch(
  () => [form.title, form.slug, form.summary, form.categoryId, form.tagIds, form.status, form.isTop],
  () => {
    dirty.value = true
  },
  { deep: true },
)

/** 从历史版本恢复：只回填编辑器，人确认后再保存（保存才会产生新版本） */
function onRestore(payload: { title?: string | null; summary?: string | null; contentMd: string; remark: string }) {
  if (payload.title) form.title = payload.title
  if (payload.summary !== undefined && payload.summary !== null) form.summary = payload.summary
  form.contentMd = payload.contentMd
  form.remark = payload.remark
  dirty.value = true
  showRevisions.value = false
  ElMessage.success('已载入该版本内容，保存后才会生效')
}

onBeforeRouteLeave(async () => {
  if (!dirty.value) return true
  try {
    await ElMessageBox.confirm('有未保存的修改，确定离开吗？', '离开确认', {
      type: 'warning',
      confirmButtonText: '离开',
      cancelButtonText: '继续编辑',
    })
    return true
  } catch {
    return false
  }
})

load()
</script>

<template>
  <div v-loading="loading" class="space-y-3">
    <!-- 顶栏 -->
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white px-3 py-2 dark:border-zinc-800 dark:bg-zinc-900">
      <el-button size="small" @click="router.push('/admin/content/article')">← 返回列表</el-button>

      <span class="text-sm font-medium">
        {{ isEditing ? '编辑文章' : '新建文章' }}
      </span>
      <el-tag v-if="form.sourceAuthor" size="small" type="info" effect="plain">
        来源：@{{ form.sourceAuthor }}
      </el-tag>

      <div class="ml-auto flex shrink-0 items-center gap-2">
        <el-input
          v-model="form.remark"
          size="small"
          placeholder="本次修改说明（可空）"
          maxlength="120"
          style="width: 190px"
        />
        <!-- EP 的 .el-select 默认 width:100%，和父级 max-content 会互相牵制，
             所以用内联宽度而不是 Tailwind 类 -->
        <el-select v-model="form.status" size="small" style="width: 104px" class="shrink-0">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已归档" :value="2" />
        </el-select>
        <el-checkbox v-model="form.isTop" size="small">置顶</el-checkbox>

        <el-button v-if="isEditing" size="small" @click="showRevisions = true">历史版本</el-button>
        <el-button size="small" :loading="saving" @click="save()">保存</el-button>
        <el-button
          v-if="form.status !== 1"
          size="small"
          type="primary"
          :loading="saving"
          @click="save(1)"
        >
          保存并发布
        </el-button>
      </div>
    </div>

    <!-- 元信息 -->
    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-2">
      <div class="space-y-1">
        <label class="text-xs text-zinc-500">标题</label>
        <el-input v-model="form.title" placeholder="文章标题" maxlength="200" show-word-limit />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">slug（留空自动由标题生成）</label>
        <el-input v-model="form.slug" placeholder="例如 hello-watercraft" maxlength="200" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">分类</label>
        <el-select v-model="form.categoryId" placeholder="选择分类" clearable class="w-full">
          <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">标签</label>
        <el-select
          v-model="form.tagIds"
          multiple
          filterable
          collapse-tags
          collapse-tags-tooltip
          placeholder="选择标签"
          class="w-full"
        >
          <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
        </el-select>
      </div>

      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">摘要（留空自动从正文提取）</label>
        <el-input v-model="form.summary" placeholder="一两句话概述" maxlength="500" show-word-limit />
      </div>

      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">封面（可空，列表卡片会显示）</label>
        <ImageUploader v-model="form.coverUrl" />
      </div>
    </div>

    <!-- 正文 + 预览 -->
    <div class="grid min-h-[50vh] gap-3 lg:h-[calc(100vh-21rem)] lg:grid-cols-2">
      <div class="flex min-h-[40vh] flex-col overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-800">
        <div class="flex items-center justify-between border-b border-zinc-200 px-3 py-1.5 text-xs text-zinc-500 dark:border-zinc-800">
          <span>Markdown</span>
          <span>{{ form.contentMd.length }} 字符</span>
        </div>
        <textarea
          v-model="form.contentMd"
          spellcheck="false"
          placeholder="# 标题&#10;&#10;正文用 Markdown 写，右侧实时预览。"
          class="h-full w-full flex-1 resize-none bg-transparent p-3 font-mono text-[13px] leading-relaxed outline-none"
        />
      </div>

      <div class="flex min-h-[40vh] flex-col overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-800">
        <div class="flex items-center justify-between border-b border-zinc-200 px-3 py-1.5 text-xs text-zinc-500 dark:border-zinc-800">
          <span>预览（服务端渲染）</span>
          <span v-if="previewLoading">渲染中…</span>
        </div>
        <div class="flex-1 overflow-y-auto p-4">
          <div v-if="!previewHtml" class="py-16 text-center text-sm text-zinc-400">
            左侧写点内容，这里会显示渲染结果
          </div>
          <!-- previewHtml 来自后端 MarkdownRenderer，已过 jsoup 白名单 -->
          <div v-else class="article-content" v-html="previewHtml" />
        </div>
      </div>
    </div>

    <!-- 历史版本 -->
    <el-drawer v-model="showRevisions" title="历史版本" size="440px">
      <AdminRevisionPanel
        v-if="editingId"
        kind="article"
        :target-id="editingId"
        :refresh-key="revisionRefresh"
        @restore="onRestore"
      />
    </el-drawer>
  </div>
</template>
