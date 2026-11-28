<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { BizError } from '@/api/http'
import { deleteMenu, getMenuTree } from '@/api/menu'
import { getDict } from '@/api/dict'
import MenuFormDialog from '@/components/biz/MenuFormDialog.vue'
import EpIcon from '@/components/biz/EpIcon.vue'
import type { DictItem, MenuEditable, MenuNode, MenuRow } from '@/types/models'

const tree = ref<MenuNode[]>([])
const rows = ref<MenuRow[]>([])
const loading = ref(false)

const typeOptions = ref<DictItem[]>([])
const iconOptions = ref<DictItem[]>([])

const dialogVisible = ref(false)
const editing = ref<MenuEditable | null>(null)
const defaultParentId = ref(0)

const typeMap = computed(() => new Map(typeOptions.value.map((item) => [item.value, item])))

function typeLabel(type: number) {
  return typeMap.value.get(String(type))?.label ?? String(type)
}

function typeTag(type: number): 'primary' | 'success' | 'warning' | 'info' | 'danger' {
  const css = typeMap.value.get(String(type))?.cssClass
  return (css ?? 'info') as 'primary' | 'success' | 'warning' | 'info' | 'danger'
}

/** 叶子节点的 children 置空，避免树形表格画出无用的展开箭头 */
function normalize(nodes: MenuNode[]): MenuRow[] {
  return nodes.map((node) => {
    const { children, ...rest } = node
    return { ...rest, children: children?.length ? normalize(children) : undefined }
  })
}

const parentOptions = computed(() => {
  const options: { id: number; label: string }[] = [{ id: 0, label: '（根级）' }]
  const walk = (nodes: MenuNode[], depth: number) => {
    for (const node of nodes) {
      if (node.type !== 2) {
        options.push({ id: node.id, label: `${'　'.repeat(depth)}${node.name}` })
      }
      if (node.children?.length) walk(node.children, depth + 1)
    }
  }
  walk(tree.value, 0)
  return options
})

async function load() {
  loading.value = true
  try {
    tree.value = await getMenuTree()
    rows.value = normalize(tree.value)
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '菜单加载失败')
  } finally {
    loading.value = false
  }
}

async function loadDicts() {
  try {
    const [types, icons] = await Promise.all([getDict('menuType'), getDict('icon')])
    typeOptions.value = types
    iconOptions.value = icons
  } catch {
    // 字典缺失不影响主流程
  }
}

function openCreate(parentId = 0) {
  editing.value = null
  defaultParentId.value = parentId
  dialogVisible.value = true
}

function openChild(row: MenuRow) {
  openCreate(row.id)
}

function openEdit(row: MenuRow) {
  editing.value = row
  defaultParentId.value = row.parentId
  dialogVisible.value = true
}

async function remove(row: MenuRow) {
  try {
    await ElMessageBox.confirm(
      `确定删除菜单「${row.name}」？若其下还有子菜单会被拒绝。`,
      '确认删除',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }

  try {
    await deleteMenu(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

onMounted(async () => {
  await Promise.all([load(), loadDicts()])
})
</script>

<template>
  <div class="rounded-xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900">
    <div class="mb-4 flex items-center justify-between">
      <div>
        <h2 class="text-base font-semibold">菜单管理</h2>
        <p class="mt-0.5 text-xs text-zinc-500">
          这里的改动会直接影响侧边栏与路由（刷新后生效）
        </p>
      </div>
      <div class="flex gap-2">
        <el-button v-perm="'system:menu:create'" type="primary" @click="openCreate(0)">
          新增
        </el-button>
        <el-button :loading="loading" @click="load">刷新</el-button>
      </div>
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      row-key="id"
      :tree-props="{ children: 'children' }"
      default-expand-all
      border
      size="small"
    >
      <el-table-column label="名称" min-width="180">
        <template #default="{ row }">
          <span class="flex items-center gap-1.5">
            <EpIcon v-if="row.icon" :name="row.icon" :size="14" />
            <span>{{ row.name }}</span>
          </span>
        </template>
      </el-table-column>

      <el-table-column label="类型" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.type)" size="small">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="path" label="路由路径" min-width="170" show-overflow-tooltip />
      <el-table-column prop="component" label="组件" min-width="190" show-overflow-tooltip />
      <el-table-column prop="access" label="权限码" min-width="170" show-overflow-tooltip />

      <el-table-column label="显示" width="70" align="center">
        <template #default="{ row }">
          <el-tag :type="row.isShow === 1 ? 'success' : 'info'" size="small">
            {{ row.isShow === 1 ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="orderNum" label="排序" width="70" align="center" />

      <el-table-column label="操作" width="180" fixed="right" align="center">
        <template #default="{ row }">
          <!-- el-table 的插槽 row 在按需引入后是 DefaultRow，需要显式还原成 MenuRow -->
          <el-button v-perm="'system:menu:create'" link type="primary" size="small" @click="openChild(row as MenuRow)">
            子项
          </el-button>
          <el-button v-perm="'system:menu:update'" link type="primary" size="small" @click="openEdit(row as MenuRow)">
            编辑
          </el-button>
          <el-button v-perm="'system:menu:delete'" link type="danger" size="small" @click="remove(row as MenuRow)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <MenuFormDialog
    v-model="dialogVisible"
    :editing="editing"
    :default-parent-id="defaultParentId"
    :parent-options="parentOptions"
    :icon-options="iconOptions"
    @saved="load"
  />
</template>
