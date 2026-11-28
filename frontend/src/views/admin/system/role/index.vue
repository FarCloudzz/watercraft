<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { createRole, deleteRole, getRoleMenuIds, getRoles, updateRole, type RoleRow } from '@/api/system'
import { getMenuTree } from '@/api/menu'
import type { MenuNode } from '@/types/models'
import { BizError } from '@/api/http'

/**
 * 角色管理。
 *
 * 角色 ↔ 菜单是一张关联表，勾选菜单就等于授予该菜单（以及其下按钮）的 access 码，
 * 所以权限配置就是这棵树。
 */
const rows = ref<RoleRow[]>([])
const menuTree = ref<MenuNode[]>([])
const loading = ref(false)

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  code: '',
  name: '',
  sort: 0,
  status: 1,
})

const treeRef = ref<{ getCheckedKeys: (leafOnly?: boolean) => Array<string | number>; setCheckedKeys: (keys: Array<string | number>) => void } | null>(null)

async function load() {
  loading.value = true
  try {
    rows.value = await getRoles()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function openCreate() {
  editingId.value = null
  form.code = ''
  form.name = ''
  form.sort = 0
  form.status = 1
  dialogVisible.value = true
  // 等对话框渲染完再清空勾选
  setTimeout(() => treeRef.value?.setCheckedKeys([]), 0)
}

async function openEdit(row: RoleRow) {
  editingId.value = row.id
  form.code = row.code
  form.name = row.name
  form.sort = row.sort
  form.status = row.status
  dialogVisible.value = true
  try {
    const ids = await getRoleMenuIds(row.id)
    setTimeout(() => treeRef.value?.setCheckedKeys(ids), 0)
  } catch {
    setTimeout(() => treeRef.value?.setCheckedKeys([]), 0)
  }
}

async function save() {
  if (!editingId.value && !form.code.trim()) {
    ElMessage.warning('角色编码不能为空')
    return
  }
  if (!form.name.trim()) {
    ElMessage.warning('角色名称不能为空')
    return
  }
  // 半选父节点不会出现在 getCheckedKeys 里，需要一起提交，否则父级菜单看不见
  const checked = (treeRef.value?.getCheckedKeys() ?? []).map(Number)
  const halfChecked = ((treeRef.value as unknown as { getHalfCheckedKeys?: () => Array<string | number> })?.getHalfCheckedKeys?.() ?? []).map(Number)
  const menuIds = [...new Set([...checked, ...halfChecked])]

  saving.value = true
  try {
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      sort: Number(form.sort) || 0,
      status: form.status,
      menuIds,
    }
    if (editingId.value) {
      await updateRole(editingId.value, payload)
      ElMessage.success('已保存')
    } else {
      await createRole(payload)
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function remove(row: RoleRow) {
  try {
    await ElMessageBox.confirm(`确定删除角色「${row.name}」吗？`, '删除角色', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteRole(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

onMounted(async () => {
  load()
  try {
    menuTree.value = await getMenuTree()
  } catch {
    // 菜单树加载失败只影响勾选
  }
})
</script>

<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <span class="text-sm font-medium">角色</span>
      <span class="text-xs text-zinc-400">勾选菜单即为授权</span>
      <div class="ml-auto">
        <el-button v-perm="'system:role:create'" size="small" type="primary" @click="openCreate">
          新建角色
        </el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="角色" min-width="200">
        <template #default="{ row }">
          <span class="font-medium">{{ row.name }}</span>
          <div class="mt-0.5 text-xs text-zinc-400">{{ row.code }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="light">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="用户数" width="90" align="center">
        <template #default="{ row }">{{ row.userCount }}</template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right" align="center">
        <template #default="{ row }">
          <el-button v-perm="'system:role:update'" link type="primary" size="small" @click="openEdit(row as RoleRow)">
            编辑
          </el-button>
          <el-button v-perm="'system:role:delete'" link type="danger" size="small" @click="remove(row as RoleRow)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑角色' : '新建角色'" width="620px">
      <div class="space-y-3">
        <div class="grid grid-cols-2 gap-3">
          <div class="space-y-1">
            <label class="text-xs text-zinc-500">编码{{ editingId ? '（不可改）' : '' }}</label>
            <el-input v-model="form.code" :disabled="!!editingId" maxlength="64" />
          </div>
          <div class="space-y-1">
            <label class="text-xs text-zinc-500">名称</label>
            <el-input v-model="form.name" maxlength="64" />
          </div>
          <div class="space-y-1">
            <label class="text-xs text-zinc-500">排序</label>
            <el-input-number v-model="form.sort" :min="0" :max="999" class="w-full" />
          </div>
          <div class="space-y-1">
            <label class="text-xs text-zinc-500">状态</label>
            <el-select v-model="form.status" class="w-full">
              <el-option label="启用" :value="1" />
              <el-option label="停用" :value="0" />
            </el-select>
          </div>
        </div>

        <div class="space-y-1">
          <label class="text-xs text-zinc-500">权限（勾选菜单与按钮）</label>
          <div class="max-h-[45vh] overflow-y-auto rounded border border-zinc-200 p-2 dark:border-zinc-700">
            <el-tree
              ref="treeRef"
              :data="menuTree"
              show-checkbox
              node-key="id"
              :props="{ label: 'name', children: 'children' }"
              default-expand-all
            />
          </div>
        </div>
      </div>

      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
