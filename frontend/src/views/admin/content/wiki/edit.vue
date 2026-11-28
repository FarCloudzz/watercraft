<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createWikiEntry, getWikiEntryById, updateWikiEntry } from '@/api/wiki'
import { previewMarkdown } from '@/api/blog'
import { BizError } from '@/api/http'
import AdminRevisionPanel from '@/components/biz/AdminRevisionPanel.vue'
import type { WikiCategory, WikiPayload } from '@/types/wiki'

/**
 * 词条编辑器。
 *
 * 和文章编辑器的区别：
 *   - 多一个「分类」（Caritas / 周期）和「关键词」（决定前台 URL）
 *   - 有**历史版本**：每次正文有变化的保存都会留快照，抽屉里可以查看、恢复
 *   - 保存时可以写一句提交说明（remark），会记进那一版
 */
const route = useRoute()
const router = useRouter()

const editingId = computed(() => {
  const raw = route.params.id
  const parsed = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null
})
const isEditing = computed(() => editingId.value !== null)

const loading = ref(false)
const saving = ref(false)
const dirty = ref(false)
const showRevisions = ref(false)
const revisionRefresh = ref(0)

const form = reactive({
  title: '',
  keyword: '',
  category: 'caritas' as WikiCategory,
  contentMd: '',
  remark: '',
  status: 0,
  version: 0,
})

// ---------------------------------------------------------------- 预览
const previewHtml = ref('')
const previewLoading = ref(false)
let previewTimer: ReturnType<typeof setTimeout> | undefined

/** 预览走服务端渲染，和最终发布用同一套规则 */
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
  if (!editingId.value) {
    dirty.value = false
    return
  }
  loading.value = true
  try {
    const detail = await getWikiEntryById(editingId.value)
    form.title = detail.title
    form.keyword = detail.keyword
    form.category = detail.category
    form.contentMd = detail.contentMd
    form.status = detail.status
    form.version = detail.version
    schedulePreview()
    dirty.value = false
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '词条加载失败')
  } finally {
    loading.value = false
  }
}

// ---------------------------------------------------------------- 保存

function buildPayload(status: number): WikiPayload {
  return {
    title: form.title.trim(),
    keyword: form.keyword.trim() || undefined,
    category: form.category,
    contentMd: form.contentMd,
    remark: form.remark.trim() || null,
    status,
    version: form.version,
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
      await updateWikiEntry(editingId.value, buildPayload(status))
      form.status = status
      // 版本号会变，重新拉一次，否则下一次保存必然 409
      const detail = await getWikiEntryById(editingId.value)
      form.version = detail.version
      form.keyword = detail.keyword
      form.remark = ''
      revisionRefresh.value += 1
      dirty.value = false
      ElMessage.success('已保存')
    } else {
      const newId = await createWikiEntry(buildPayload(status))
      dirty.value = false
      ElMessage.success('已创建')
      await router.replace(`/admin/content/wiki/${newId}`)
      return
    }
  } catch (error) {
    if (error instanceof BizError && error.code === 409) {
      ElMessage.error('保存冲突：这个词条已被其他窗口修改，请刷新页面后重试')
      return
    }
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

/** 从历史版本恢复：只把内容塞回编辑器，人确认后再保存 */
function onRestore(payload: { contentMd: string; remark: string }) {
  form.contentMd = payload.contentMd
  form.remark = payload.remark
  dirty.value = true
  showRevisions.value = false
  ElMessage.success('已载入该版本内容，保存后才会生效')
}

watch(
  () => form.contentMd,
  () => {
    dirty.value = true
    schedulePreview()
  },
)

watch(
  () => [form.title, form.keyword, form.category, form.status, form.remark],
  () => {
    dirty.value = true
  },
)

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
      <el-button size="small" @click="router.push('/admin/content/wiki')">← 返回列表</el-button>

      <span class="text-sm font-medium">{{ isEditing ? '编辑词条' : '新建词条' }}</span>
      <el-tag v-if="isEditing" size="small" effect="plain">v{{ form.version }}</el-tag>

      <div class="ml-auto flex shrink-0 items-center gap-2">
        <el-input
          v-model="form.remark"
          size="small"
          placeholder="本次修改说明（可空）"
          maxlength="120"
          style="width: 200px"
        />
        <!-- EP 的 el-select 默认 width:100%，flex 行里要用内联宽度 -->
        <el-select v-model="form.status" size="small" style="width: 104px" class="shrink-0">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
        </el-select>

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
    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-3">
      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">标题</label>
        <el-input v-model="form.title" placeholder="词条标题" maxlength="200" show-word-limit />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">分类</label>
        <el-select v-model="form.category" class="w-full">
          <el-option label="Caritas" value="caritas" />
          <el-option label="周期" value="period" />
        </el-select>
      </div>

      <div class="space-y-1 md:col-span-3">
        <label class="text-xs text-zinc-500">
          关键词（决定前台 URL：/wiki/{{ form.category }}/关键词，留空则从标题生成）
        </label>
        <el-input v-model="form.keyword" placeholder="例如 caritas" maxlength="100" />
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
          placeholder="正文用 Markdown 写，右侧实时预览。标题不用重复写，页面顶部已经有了。"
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
        kind="wiki"
        :target-id="editingId"
        :refresh-key="revisionRefresh"
        @restore="onRestore"
      />
    </el-drawer>
  </div>
</template>
