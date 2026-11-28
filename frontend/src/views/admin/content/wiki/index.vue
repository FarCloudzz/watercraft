<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteWikiEntry, getWikiEntries } from '@/api/wiki'
import { BizError } from '@/api/http'
import type { WikiCategory, WikiSummary } from '@/types/wiki'

/**
 * 词条管理列表。
 *
 * 和文章列表的区别：词条没有分类树、没有标签、没有置顶，
 * 但有「分类（Caritas / 周期）」和「版本号」——版本号是乐观锁的依据，放在列表里方便排查冲突。
 */
const router = useRouter()

const rows = ref<WikiSummary[]>([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  // 后台不限分类，默认全部
  category: undefined as WikiCategory | undefined,
  keyword: '',
})

const CATEGORY_META: Record<string, { label: string; type: 'primary' | 'success' | 'info' }> = {
  caritas: { label: 'Caritas', type: 'primary' },
  period: { label: '周期', type: 'success' },
}

const STATUS_META: Record<number, { label: string; type: 'info' | 'success' }> = {
  0: { label: '草稿', type: 'info' },
  1: { label: '已发布', type: 'success' },
}

async function load() {
  loading.value = true
  try {
    const result = await getWikiEntries({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      query: query.keyword.trim() || undefined,
      category: query.category,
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

function reset() {
  query.category = undefined
  query.keyword = ''
  query.pageNum = 1
  load()
}

async function remove(row: WikiSummary) {
  try {
    await ElMessageBox.confirm(
      `确定删除词条《${row.title}》吗？删除后前台立即不可见。`,
      '删除词条',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteWikiEntry(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum -= 1
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

function formatTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

onMounted(load)
</script>

<template>
  <div class="space-y-4">
    <!-- 筛选 -->
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <!-- EP 的 el-select 默认 width:100%，flex 行里会各占满一行，所以用内联宽度 -->
      <el-select
        v-model="query.category"
        placeholder="全部分类"
        clearable
        size="small"
        style="width: 130px"
        @change="search"
      >
        <el-option label="Caritas" value="caritas" />
        <el-option label="周期" value="period" />
      </el-select>

      <el-input
        v-model="query.keyword"
        placeholder="搜索关键词或标题"
        clearable
        size="small"
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />

      <el-button size="small" type="primary" @click="search">搜索</el-button>
      <el-button size="small" @click="reset">重置</el-button>

      <div class="ml-auto flex items-center gap-2">
        <span class="text-xs text-zinc-400">共 {{ total }} 个</span>
        <el-button size="small" type="primary" @click="router.push('/admin/content/wiki/new')">
          新建词条
        </el-button>
      </div>
    </div>

    <!-- 列表 -->
    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="标题" min-width="260">
        <template #default="{ row }">
          <span class="truncate font-medium">{{ row.title }}</span>
          <div class="mt-0.5 truncate text-xs text-zinc-400">{{ row.excerpt }}</div>
        </template>
      </el-table-column>

      <el-table-column label="分类" width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="CATEGORY_META[row.category]?.type ?? 'info'" effect="light">
            {{ CATEGORY_META[row.category]?.label ?? row.category }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="关键词" width="140" align="center">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">{{ row.keyword }}</span>
        </template>
      </el-table-column>

      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="STATUS_META[row.status]?.type ?? 'info'" effect="light">
            {{ STATUS_META[row.status]?.label ?? row.status }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="版本" width="70" align="center">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">v{{ row.version }}</span>
        </template>
      </el-table-column>

      <el-table-column label="更新时间" width="150" align="center">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">{{ formatTime(row.updatedAt) }}</span>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="150" fixed="right" align="center">
        <template #default="{ row }">
          <el-button
            link
            type="primary"
            size="small"
            @click="router.push(`/admin/content/wiki/${row.id}`)"
          >
            编辑
          </el-button>
          <el-button
            v-perm="'content:wiki:delete'"
            link
            type="danger"
            size="small"
            @click="remove(row as WikiSummary)"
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
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        size="small"
        @current-change="load"
        @size-change="search"
      />
    </div>
  </div>
</template>
