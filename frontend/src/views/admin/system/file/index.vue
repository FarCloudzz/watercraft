<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteFile, getFiles, type StoredFile } from '@/api/file'
import { BizError } from '@/api/http'

/**
 * 文件管理。
 *
 * 上传是**按内容去重**的：同一张图只会有一条记录，所以这里看到的就是磁盘上真实存在的文件。
 *
 * 删除是真删（库 + 盘）。不检查引用关系 —— 引用散在文章/词条/生活记录的正文里，
 * 逐条扫描代价太高，所以删除前给出明确提示。
 */
const rows = ref<StoredFile[]>([])
const loading = ref(false)
const total = ref(0)
const uploading = ref(false)
const fileInput = ref<HTMLInputElement | null>(null)

const query = reactive({
  pageNum: 1,
  pageSize: 24,
  keyword: '',
})

async function load() {
  loading.value = true
  try {
    const result = await getFiles({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword.trim() || undefined,
    })
    rows.value = result.list
    total.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

async function copy(url: string) {
  try {
    await navigator.clipboard.writeText(url)
    ElMessage.success('地址已复制')
  } catch {
    ElMessage.warning('浏览器不允许自动复制，请手动选中')
  }
}

async function remove(row: StoredFile) {
  try {
    await ElMessageBox.confirm(
      `删除「${row.originalName}」会同时删掉磁盘文件。\n如果文章、词条或生活记录里引用了它，那些页面会裂图。\n\n确定删除吗？`,
      '删除文件',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await deleteFile(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum -= 1
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

/** 这里上传只是顺手：同一个文件已在别处传过会直接去重 */
async function handleUpload(files: FileList | null) {
  if (!files || files.length === 0) return
  uploading.value = true
  try {
    const { uploadImage } = await import('@/api/file')
    let deduped = 0
    for (const file of Array.from(files)) {
      const result = await uploadImage(file)
      if (result.deduped) deduped += 1
    }
    ElMessage.success(deduped > 0 ? `上传完成，其中 ${deduped} 个是重复文件` : '上传完成')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '上传失败')
  } finally {
    uploading.value = false
    if (fileInput.value) fileInput.value.value = ''
  }
}

function formatSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <el-input
        v-model="query.keyword"
        placeholder="文件名或地址"
        clearable
        size="small"
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-button size="small" type="primary" @click="search">搜索</el-button>

      <div class="ml-auto flex items-center gap-2">
        <span class="text-xs text-zinc-400">共 {{ total }} 个文件</span>
        <el-button v-perm="'system:file:upload'" size="small" type="primary" :loading="uploading" @click="fileInput?.click()">
          {{ uploading ? '上传中…' : '上传文件' }}
        </el-button>
      </div>
    </div>

    <div v-loading="loading" class="min-h-[200px]">
      <div v-if="!loading && rows.length === 0" class="py-16 text-center text-sm text-zinc-400">
        还没有文件
      </div>

      <div v-else class="grid gap-3 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        <div
          v-for="row in rows"
          :key="row.id"
          class="group overflow-hidden rounded-lg border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900"
        >
          <div class="h-32 overflow-hidden bg-zinc-100 dark:bg-zinc-800">
            <img :src="row.url" :alt="row.originalName" class="h-full w-full object-cover" loading="lazy" />
          </div>
          <div class="space-y-1 p-2.5">
            <p class="truncate text-xs font-medium" :title="row.originalName">{{ row.originalName }}</p>
            <p class="text-[11px] text-zinc-400">{{ formatSize(row.size) }} · {{ formatTime(row.createdAt) }}</p>
            <div class="flex items-center gap-2 pt-1 text-[11px]">
              <button type="button" class="text-sky-600 hover:underline dark:text-sky-400" @click="copy(row.url)">
                复制地址
              </button>
              <button
                v-perm="'system:file:delete'"
                type="button"
                class="text-red-500 hover:underline"
                @click="remove(row)"
              >
                删除
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="flex justify-end">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[24, 48, 96]"
        layout="total, sizes, prev, pager, next"
        background
        size="small"
        @current-change="load"
        @size-change="search"
      />
    </div>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/webp,image/gif,image/avif"
      multiple
      class="hidden"
      @change="handleUpload(($event.target as HTMLInputElement).files)"
    />
  </div>
</template>
