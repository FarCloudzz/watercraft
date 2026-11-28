<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createWork, getWork, updateWork } from '@/api/work'
import { previewMarkdown } from '@/api/blog'
import { BizError } from '@/api/http'
import ImageUploader from '@/components/biz/ImageUploader.vue'

/**
 * 作品编辑器。
 *
 * 和文章编辑器的区别：没有标签/分类/置顶，但有技术栈、仓库地址、演示地址和排序。
 * 正文同样走服务端预览，保证和前台渲染一致。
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

const form = reactive({
  title: '',
  summary: '',
  coverUrl: '',
  contentMd: '',
  tech: [] as string[],
  repoUrl: '',
  demoUrl: '',
  sort: 0,
  status: 1,
})

const techInput = ref('')

const previewHtml = ref('')
const previewLoading = ref(false)
let previewTimer: ReturnType<typeof setTimeout> | undefined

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

function addTech() {
  const value = techInput.value.trim()
  if (!value) return
  if (!form.tech.includes(value)) form.tech.push(value)
  techInput.value = ''
}

function removeTech(index: number) {
  form.tech.splice(index, 1)
}

async function load() {
  if (!editingId.value) return
  loading.value = true
  try {
    const detail = await getWork(editingId.value)
    form.title = detail.title
    form.summary = detail.summary ?? ''
    form.coverUrl = detail.coverUrl ?? ''
    form.contentMd = detail.contentMd
    form.tech = [...detail.tech]
    form.repoUrl = detail.repoUrl ?? ''
    form.demoUrl = detail.demoUrl ?? ''
    form.sort = detail.sort
    form.status = detail.status
    schedulePreview()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.title.trim()) {
    ElMessage.warning('标题不能为空')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      summary: form.summary.trim() || null,
      coverUrl: form.coverUrl.trim() || null,
      contentMd: form.contentMd,
      tech: form.tech,
      repoUrl: form.repoUrl.trim() || null,
      demoUrl: form.demoUrl.trim() || null,
      sort: Number(form.sort) || 0,
      status: form.status,
    }
    if (isEditing.value && editingId.value) {
      await updateWork(editingId.value, payload)
      ElMessage.success('已保存')
    } else {
      const newId = await createWork(payload)
      ElMessage.success('已创建')
      await router.replace(`/admin/content/work/${newId}`)
      return
    }
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

load()
</script>

<template>
  <div v-loading="loading" class="space-y-3">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white px-3 py-2 dark:border-zinc-800 dark:bg-zinc-900">
      <el-button size="small" @click="router.push('/admin/content/work')">← 返回列表</el-button>
      <span class="text-sm font-medium">{{ isEditing ? '编辑作品' : '新建作品' }}</span>

      <div class="ml-auto flex shrink-0 items-center gap-2">
        <el-select v-model="form.status" size="small" style="width: 104px">
          <el-option label="展示" :value="1" />
          <el-option label="隐藏" :value="0" />
        </el-select>
        <el-input-number v-model="form.sort" size="small" :min="0" :max="999" style="width: 110px" />
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>

    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-2">
      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">标题</label>
        <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="作品名" />
      </div>

      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">简介（列表页显示）</label>
        <el-input v-model="form.summary" maxlength="300" show-word-limit placeholder="一句话说清楚它是什么" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">封面</label>
        <ImageUploader v-model="form.coverUrl" hint="可不上传，列表页会显示占位图标" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">排序（小的在前）</label>
        <el-input-number v-model="form.sort" :min="0" :max="999" class="w-full" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">仓库地址</label>
        <el-input v-model="form.repoUrl" placeholder="https://github.com/..." />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">演示地址</label>
        <el-input v-model="form.demoUrl" placeholder="https://..." />
      </div>

      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">技术栈（回车添加）</label>
        <div class="flex gap-2">
          <el-input v-model="techInput" placeholder="例如 Spring Boot" @keyup.enter="addTech" />
          <el-button @click="addTech">添加</el-button>
        </div>
        <div v-if="form.tech.length" class="mt-1 flex flex-wrap gap-1">
          <el-tag
            v-for="(tech, index) in form.tech"
            :key="tech"
            closable
            size="small"
            @close="removeTech(index)"
          >
            {{ tech }}
          </el-tag>
        </div>
      </div>
    </div>

    <div class="grid min-h-[40vh] gap-3 lg:h-[calc(100vh-24rem)] lg:grid-cols-2">
      <div class="flex min-h-[36vh] flex-col overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-800">
        <div class="flex items-center justify-between border-b border-zinc-200 px-3 py-1.5 text-xs text-zinc-500 dark:border-zinc-800">
          <span>Markdown</span>
          <span>{{ form.contentMd.length }} 字符</span>
        </div>
        <textarea
          v-model="form.contentMd"
          spellcheck="false"
          placeholder="项目背景、做了什么、踩过什么坑…"
          class="h-full w-full flex-1 resize-none bg-transparent p-3 font-mono text-[13px] leading-relaxed outline-none"
        />
      </div>

      <div class="flex min-h-[36vh] flex-col overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-800">
        <div class="flex items-center justify-between border-b border-zinc-200 px-3 py-1.5 text-xs text-zinc-500 dark:border-zinc-800">
          <span>预览（服务端渲染）</span>
          <span v-if="previewLoading">渲染中…</span>
        </div>
        <div class="flex-1 overflow-y-auto p-4">
          <div v-if="!previewHtml" class="py-16 text-center text-sm text-zinc-400">
            左侧写点内容，这里会显示渲染结果
          </div>
          <div v-else class="article-content" v-html="previewHtml" />
        </div>
      </div>
    </div>
  </div>
</template>
