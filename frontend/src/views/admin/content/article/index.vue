<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteArticle,
  getArticleById,
  getArticles,
  getCategoriesFlat,
  updateArticle,
} from '@/api/blog'
import { BizError } from '@/api/http'
import type { ArticlePayload, ArticleSummary, BlogCategory } from '@/types/blog'

const router = useRouter()

const rows = ref<ArticleSummary[]>([])
const categories = ref<BlogCategory[]>([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  status: undefined as number | undefined,
  categoryId: undefined as number | undefined,
  keyword: '',
})

const STATUS_META: Record<number, { label: string; type: 'info' | 'success' | 'warning' }> = {
  0: { label: '草稿', type: 'info' },
  1: { label: '已发布', type: 'success' },
  2: { label: '已归档', type: 'warning' },
}

const categoryName = computed(() => {
  const map = new Map<number, string>()
  for (const item of categories.value) map.set(item.id, item.name)
  return (id: number | null) => (id ? (map.get(id) ?? '-') : '-')
})

async function load() {
  loading.value = true
  try {
    const result = await getArticles({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      status: query.status,
      categoryId: query.categoryId,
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

function reset() {
  query.status = undefined
  query.categoryId = undefined
  query.keyword = ''
  query.pageNum = 1
  load()
}

/**
 * 局部修改（置顶 / 上下架）。
 *
 * 后端 update 是全量更新，所以先取一次详情把内容带上，再覆盖要改的字段。
 */
async function patch(row: ArticleSummary, change: Partial<ArticlePayload>) {
  try {
    const detail = await getArticleById(row.id)
    await updateArticle(row.id, {
      title: detail.title,
      slug: detail.slug,
      summary: detail.summary,
      coverUrl: detail.coverUrl,
      contentMd: detail.contentMd,
      categoryId: detail.categoryId,
      status: detail.status,
      isTop: detail.isTop,
      tagIds: detail.tags.map((tag) => tag.id),
      version: detail.version,
      sourceAuthor: detail.sourceAuthor,
      sourceUrl: detail.sourceUrl,
      ...change,
    })
    ElMessage.success('已更新')
    await load()
  } catch (error) {
    if (error instanceof BizError && error.code === 409) {
      ElMessage.warning('文章已被其他窗口修改，请刷新后再试')
      return
    }
    ElMessage.error(error instanceof BizError ? error.message : '更新失败')
  }
}

function toggleTop(row: ArticleSummary) {
  return patch(row, { isTop: !row.isTop })
}

function toggleStatus(row: ArticleSummary) {
  return patch(row, { status: row.status === 1 ? 0 : 1 })
}

async function remove(row: ArticleSummary) {
  try {
    await ElMessageBox.confirm(
      `确定删除《${row.title}》吗？删除后前台立即不可见。`,
      '删除文章',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteArticle(row.id)
    ElMessage.success('已删除')
    if (rows.value.length === 1 && query.pageNum > 1) query.pageNum -= 1
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

onMounted(async () => {
  load()
  try {
    categories.value = await getCategoriesFlat()
  } catch {
    // 分类加载失败不影响列表
  }
})
</script>

<template>
  <div class="space-y-4">
    <!-- 筛选 -->
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <!-- EP 的 el-select / el-input 默认 width:100%，在 flex 行里会各自占满一行，
           所以宽度用内联样式（Tailwind 的 w-32 会被 EP 的样式覆盖） -->
      <el-select v-model="query.status" placeholder="全部状态" clearable size="small" style="width: 130px" @change="search">
        <el-option label="草稿" :value="0" />
        <el-option label="已发布" :value="1" />
        <el-option label="已归档" :value="2" />
      </el-select>

      <el-select v-model="query.categoryId" placeholder="全部分类" clearable size="small" style="width: 130px" @change="search">
        <el-option v-for="item in categories" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>

      <el-input
        v-model="query.keyword"
        placeholder="搜索标题或摘要"
        clearable
        size="small"
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />

      <el-button size="small" type="primary" @click="search">搜索</el-button>
      <el-button size="small" @click="reset">重置</el-button>

      <div class="ml-auto flex items-center gap-2">
        <span class="text-xs text-zinc-400">共 {{ total }} 篇</span>
        <el-button size="small" type="primary" @click="router.push('/admin/content/article/new')">
          新建文章
        </el-button>
      </div>
    </div>

    <!-- 列表 -->
    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="标题" min-width="280">
        <template #default="{ row }">
          <div class="flex items-center gap-1.5">
            <el-tag v-if="row.isTop" size="small" type="warning" effect="plain">置顶</el-tag>
            <span class="truncate font-medium">{{ row.title }}</span>
          </div>
          <div class="mt-0.5 truncate text-xs text-zinc-400">{{ row.slug }}</div>
        </template>
      </el-table-column>

      <el-table-column label="分类" width="90" align="center">
        <template #default="{ row }">
          {{ categoryName(row.categoryId) }}
        </template>
      </el-table-column>

      <el-table-column label="来源" width="110" align="center">
        <template #default="{ row }">
          <span v-if="row.sourceAuthor" class="text-xs text-zinc-500">@{{ row.sourceAuthor }}</span>
          <span v-else class="text-xs text-zinc-400">原创</span>
        </template>
      </el-table-column>

      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="STATUS_META[row.status]?.type ?? 'info'" effect="light">
            {{ STATUS_META[row.status]?.label ?? row.status }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="viewCount" label="阅读" width="70" align="center" />

      <el-table-column label="操作" width="230" fixed="right" align="center">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="router.push(`/admin/content/article/${row.id}`)">
            编辑
          </el-button>
          <el-button
            v-perm="'content:article:publish'"
            link
            type="primary"
            size="small"
            @click="toggleStatus(row as ArticleSummary)"
          >
            {{ row.status === 1 ? '转草稿' : '发布' }}
          </el-button>
          <el-button
            v-perm="'content:article:update'"
            link
            type="primary"
            size="small"
            @click="toggleTop(row as ArticleSummary)"
          >
            {{ row.isTop ? '取消置顶' : '置顶' }}
          </el-button>
          <el-button
            v-perm="'content:article:delete'"
            link
            type="danger"
            size="small"
            @click="remove(row as ArticleSummary)"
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
