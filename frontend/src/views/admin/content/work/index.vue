<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteWork, getWorks } from '@/api/work'
import { BizError } from '@/api/http'
import type { WorkSummary } from '@/types/work'

/** 作品管理列表 */
const router = useRouter()

const rows = ref<WorkSummary[]>([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
})

const STATUS_META: Record<number, { label: string; type: 'success' | 'info' }> = {
  0: { label: '隐藏', type: 'info' },
  1: { label: '展示', type: 'success' },
}

async function load() {
  loading.value = true
  try {
    const result = await getWorks({ pageNum: query.pageNum, pageSize: query.pageSize })
    rows.value = result.list
    total.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function remove(row: WorkSummary) {
  try {
    await ElMessageBox.confirm(`确定删除《${row.title}》吗？`, '删除作品', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteWork(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum -= 1
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <span class="text-sm font-medium">作品</span>
      <span class="text-xs text-zinc-400">共 {{ total }} 个 · 按 sort 升序</span>
      <el-button size="small" class="ml-1" @click="load">刷新</el-button>
      <div class="ml-auto">
        <el-button size="small" type="primary" @click="router.push('/admin/content/work/new')">
          新建作品
        </el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="作品" min-width="260">
        <template #default="{ row }">
          <span class="font-medium">{{ row.title }}</span>
          <div class="mt-0.5 truncate text-xs text-zinc-400">{{ row.summary }}</div>
        </template>
      </el-table-column>

      <el-table-column label="技术栈" min-width="200">
        <template #default="{ row }">
          <div class="flex flex-wrap gap-1">
            <el-tag v-for="tech in row.tech" :key="tech" size="small" effect="plain">{{ tech }}</el-tag>
          </div>
        </template>
      </el-table-column>

      <el-table-column label="排序" width="70" align="center">
        <template #default="{ row }">{{ row.sort }}</template>
      </el-table-column>

      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="STATUS_META[row.status]?.type ?? 'info'" effect="light">
            {{ STATUS_META[row.status]?.label ?? row.status }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="router.push(`/admin/content/work/${row.id}`)">
            编辑
          </el-button>
          <el-button
            v-perm="'content:work:delete'"
            link
            type="danger"
            size="small"
            @click="remove(row as WorkSummary)"
          >
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="flex justify-end">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        size="small"
        @current-change="load"
        @size-change="load"
      />
    </div>
  </div>
</template>
