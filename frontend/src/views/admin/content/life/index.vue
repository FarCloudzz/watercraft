<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteLifeMoment, getLifeMoments } from '@/api/life'
import { BizError } from '@/api/http'
import type { LifeMomentSummary } from '@/types/life'

/** 生活记录列表：一条记录就是一张卡片，编辑内容比筛选项更重要，所以这里只留分页 */
const router = useRouter()

const rows = ref<LifeMomentSummary[]>([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
})

async function load() {
  loading.value = true
  try {
    const result = await getLifeMoments({ pageNum: query.pageNum, pageSize: query.pageSize })
    rows.value = result.list
    total.value = result.total
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function remove(row: LifeMomentSummary) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.title ?? '这条记录'}」吗？删除后前台立即不可见。`,
      '删除生活记录',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteLifeMoment(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum -= 1
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

function formatTime(value: string | null) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <span class="text-sm font-medium">生活记录</span>
      <span class="text-xs text-zinc-400">共 {{ total }} 条</span>

      <el-button size="small" class="ml-1" @click="load">刷新</el-button>

      <div class="ml-auto">
        <el-button size="small" type="primary" @click="router.push('/admin/content/life/new')">
          新建记录
        </el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="记录" min-width="280">
        <template #default="{ row }">
          <span class="font-medium">{{ row.title ?? '(无标题)' }}</span>
          <div class="mt-0.5 text-xs text-zinc-400">
            {{ row.mood ? row.mood + ' · ' : '' }}{{ row.location ?? '未填地点' }}
          </div>
        </template>
      </el-table-column>

      <el-table-column label="图片" width="80" align="center">
        <template #default="{ row }">{{ row.imageCount }}</template>
      </el-table-column>

      <el-table-column label="发生时间" width="150" align="center">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">{{ formatTime(row.takenAt ?? row.createdAt) }}</span>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            size="small"
            @click="router.push(`/admin/content/life/${row.id}`)"
          >
            编辑
          </el-button>
          <el-button
            v-perm="'content:life:delete'"
            link
            type="danger"
            size="small"
            @click="remove(row as LifeMomentSummary)"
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
