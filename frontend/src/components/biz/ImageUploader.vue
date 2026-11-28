<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '@/api/file'
import { BizError } from '@/api/http'

/**
 * 图片上传。
 *
 * 两种模式共用一套界面：`multiple` 为 false 时只留一张（替换而不是追加）。
 * 除了点选/拖拽上传，还保留一个「粘贴地址」的输入框 —— 站点里已经有一些
 * 打包进仓库的图片（/images/xxx.webp），那些不需要重新上传。
 */
const props = defineProps<{
  modelValue: string | string[]
  multiple?: boolean
  /** 多图模式下的数量上限 */
  max?: number
  hint?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string | string[]]
}>()

const uploading = ref(false)
const progress = ref(0)
const dragOver = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)
const manualUrl = ref('')

const urls = computed<string[]>(() => {
  if (Array.isArray(props.modelValue)) return props.modelValue
  return props.modelValue ? [props.modelValue] : []
})

const limitReached = computed(() => !!props.max && urls.value.length >= props.max)

function commit(next: string[]) {
  emit('update:modelValue', props.multiple ? next : (next[0] ?? ''))
}

function pick() {
  if (limitReached.value) {
    ElMessage.warning(`最多 ${props.max} 张`)
    return
  }
  fileInput.value?.click()
}

async function handleFiles(files: FileList | null) {
  if (!files || files.length === 0) return
  const list = Array.from(files)
  const remain = props.multiple ? (props.max ? props.max - urls.value.length : list.length) : 1
  const selected = list.slice(0, Math.max(remain, 0))
  if (selected.length === 0) return

  uploading.value = true
  const added: string[] = []
  try {
    for (const file of selected) {
      progress.value = 0
      const result = await uploadImage(file, (percent) => {
        progress.value = percent
      })
      added.push(result.url)
    }
    commit(props.multiple ? [...urls.value, ...added] : [added[0]])
    ElMessage.success(selected.length > 1 ? `已上传 ${selected.length} 张` : '已上传')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '上传失败')
  } finally {
    uploading.value = false
    progress.value = 0
    if (fileInput.value) fileInput.value.value = ''
  }
}

function onDrop(event: DragEvent) {
  dragOver.value = false
  void handleFiles(event.dataTransfer?.files ?? null)
}

function remove(index: number) {
  const next = [...urls.value]
  next.splice(index, 1)
  commit(next)
}

function addManual() {
  const url = manualUrl.value.trim()
  if (!url) return
  if (urls.value.includes(url)) {
    ElMessage.warning('这张图已经加过了')
    return
  }
  if (!props.multiple) {
    commit([url])
  } else {
    if (limitReached.value) {
      ElMessage.warning(`最多 ${props.max} 张`)
      return
    }
    commit([...urls.value, url])
  }
  manualUrl.value = ''
}
</script>

<template>
  <div class="space-y-2">
    <div
      class="grid gap-2"
      :class="multiple ? 'sm:grid-cols-3 lg:grid-cols-4' : 'max-w-[200px]'"
      @dragover.prevent="dragOver = true"
      @dragleave.prevent="dragOver = false"
      @drop.prevent="onDrop"
    >
      <div
        v-for="(url, index) in urls"
        :key="url"
        class="group relative aspect-square overflow-hidden rounded-lg border border-zinc-200 dark:border-zinc-700"
        :class="dragOver ? 'ring-2 ring-sky-400' : ''"
      >
        <img :src="url" :alt="`图片 ${index + 1}`" class="h-full w-full object-cover" />
        <button
          type="button"
          class="absolute right-1 top-1 rounded bg-black/60 px-1.5 py-0.5 text-[11px] text-white opacity-0 transition group-hover:opacity-100"
          @click="remove(index)"
        >
          移除
        </button>
      </div>

      <button
        v-if="!limitReached || multiple"
        type="button"
        class="flex aspect-square flex-col items-center justify-center gap-1 rounded-lg border border-dashed text-xs transition"
        :class="
          dragOver
            ? 'border-sky-400 bg-sky-50 text-sky-600 dark:bg-sky-500/10'
            : 'border-zinc-300 text-zinc-400 hover:border-zinc-400 hover:text-zinc-600 dark:border-zinc-700 dark:hover:border-zinc-500'
        "
        :disabled="uploading"
        @click="pick"
      >
        <span class="text-2xl leading-none">{{ uploading ? `${progress}%` : '+' }}</span>
        <span>{{ uploading ? '上传中' : '上传图片' }}</span>
      </button>
    </div>

    <p v-if="hint" class="text-xs text-zinc-400">{{ hint }}</p>
    <p class="text-xs text-zinc-400">
      支持 png / jpg / webp / gif / avif，单张不超过 10MB；相同内容只存一份。
    </p>

    <div class="flex gap-2">
      <el-input v-model="manualUrl" size="small" placeholder="或粘贴已有图片地址，如 /images/me1.webp" @keyup.enter="addManual" />
      <el-button size="small" @click="addManual">添加</el-button>
    </div>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/webp,image/gif,image/avif"
      :multiple="multiple"
      class="hidden"
      @change="handleFiles(($event.target as HTMLInputElement).files)"
    />
  </div>
</template>
