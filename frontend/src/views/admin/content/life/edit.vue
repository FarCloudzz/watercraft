<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createLifeMoment, getLifeMoment, updateLifeMoment } from '@/api/life'
import { BizError } from '@/api/http'

/**
 * 生活记录编辑器。
 *
 * 比文章简单得多：没有分类、标签、状态，只有时间 / 地点 / 心情 / 正文 / 图片。
 * 图片目前填 URL（上传功能要等文件管理模块），填了就即时预览。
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
  contentMd: '',
  images: [] as string[],
  mood: '',
  location: '',
  takenAt: null as string | null,
})

const imageInput = ref('')

function addImage() {
  const url = imageInput.value.trim()
  if (!url) return
  if (form.images.includes(url)) {
    ElMessage.warning('这张图已经加过了')
    return
  }
  form.images.push(url)
  imageInput.value = ''
}

function removeImage(index: number) {
  form.images.splice(index, 1)
}

async function load() {
  if (!editingId.value) return
  loading.value = true
  try {
    const detail = await getLifeMoment(editingId.value)
    form.title = detail.title ?? ''
    form.contentMd = detail.contentMd
    form.images = [...detail.images]
    form.mood = detail.mood ?? ''
    form.location = detail.location ?? ''
    form.takenAt = detail.takenAt
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const payload = {
      title: form.title.trim() || null,
      contentMd: form.contentMd,
      images: form.images,
      mood: form.mood.trim() || null,
      location: form.location.trim() || null,
      takenAt: form.takenAt,
    }
    if (isEditing.value && editingId.value) {
      await updateLifeMoment(editingId.value, payload)
      ElMessage.success('已保存')
    } else {
      const newId = await createLifeMoment(payload)
      ElMessage.success('已创建')
      await router.replace(`/admin/content/life/${newId}`)
      return
    }
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="space-y-3">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white px-3 py-2 dark:border-zinc-800 dark:bg-zinc-900">
      <el-button size="small" @click="router.push('/admin/content/life')">← 返回列表</el-button>
      <span class="text-sm font-medium">{{ isEditing ? '编辑记录' : '新建记录' }}</span>
      <div class="ml-auto">
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>

    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-2">
      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">标题（可空，前台就会只显示日期）</label>
        <el-input v-model="form.title" maxlength="200" show-word-limit placeholder="例如 去海边走了走" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">发生时间（用于排序，可空）</label>
        <el-date-picker
          v-model="form.takenAt"
          type="datetime"
          placeholder="选择时间"
          value-format="YYYY-MM-DDTHH:mm:ssZ"
          class="w-full"
        />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">地点</label>
        <el-input v-model="form.location" maxlength="128" placeholder="例如 青岛" />
      </div>

      <div class="space-y-1">
        <label class="text-xs text-zinc-500">心情（一个词）</label>
        <el-input v-model="form.mood" maxlength="32" placeholder="例如 平静" />
      </div>
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <label class="text-xs text-zinc-500">正文（纯文本，换行会保留）</label>
      <textarea
        v-model="form.contentMd"
        rows="5"
        placeholder="今天发生了什么…"
        class="mt-1 w-full resize-y rounded border border-zinc-200 bg-transparent p-2 text-sm leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
      />
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <div class="mb-2 flex items-center gap-2">
        <label class="text-xs text-zinc-500">图片（填 URL；第一张会被当封面）</label>
        <span class="text-xs text-zinc-400">{{ form.images.length }} 张</span>
      </div>

      <div class="flex gap-2">
        <el-input
          v-model="imageInput"
          size="small"
          placeholder="例如 /images/photo1.jpg"
          @keyup.enter="addImage"
        />
        <el-button size="small" @click="addImage">添加</el-button>
      </div>

      <div v-if="form.images.length" class="mt-3 grid gap-2 sm:grid-cols-3 lg:grid-cols-4">
        <div
          v-for="(image, index) in form.images"
          :key="image"
          class="group relative overflow-hidden rounded border border-zinc-200 dark:border-zinc-700"
        >
          <img :src="image" :alt="`图片 ${index + 1}`" class="h-24 w-full object-cover" />
          <button
            type="button"
            class="absolute right-1 top-1 rounded bg-black/60 px-1.5 py-0.5 text-[11px] text-white opacity-0 transition group-hover:opacity-100"
            @click="removeImage(index)"
          >
            移除
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
