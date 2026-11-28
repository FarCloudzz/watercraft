<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createUser,
  deleteUser,
  getRoles,
  getUsers,
  resetUserPassword,
  updateUser,
  type RoleRow,
  type UserRow,
} from '@/api/system'
import { BizError } from '@/api/http'

/**
 * 用户管理。
 *
 * 新建/编辑在同一个对话框里。编辑时密码留空表示不改 ——
 * 重置密码另有一个按钮，避免改个昵称就把密码一起覆盖掉。
 */
const rows = ref<UserRow[]>([])
const roles = ref<RoleRow[]>([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: undefined as number | undefined,
})

const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)

const form = reactive({
  username: '',
  email: '',
  nickname: '',
  password: '',
  status: 1,
  roleIds: [] as number[],
})

async function load() {
  loading.value = true
  try {
    const result = await getUsers({
      pageNum: query.pageNum,
      pageSize: query.pageSize,
      keyword: query.keyword.trim() || undefined,
      status: query.status,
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

function openCreate() {
  editingId.value = null
  form.username = ''
  form.email = ''
  form.nickname = ''
  form.password = ''
  form.status = 1
  form.roleIds = []
  dialogVisible.value = true
}

function openEdit(row: UserRow) {
  editingId.value = row.id
  form.username = row.username
  form.email = row.email ?? ''
  form.nickname = row.nickname ?? ''
  form.password = ''
  form.status = row.status
  form.roleIds = [...row.roleIds]
  dialogVisible.value = true
}

async function save() {
  if (!form.username.trim()) {
    ElMessage.warning('用户名不能为空')
    return
  }
  if (!editingId.value && form.password.length < 6) {
    ElMessage.warning('新建用户时密码至少 6 位')
    return
  }
  saving.value = true
  try {
    const payload = {
      username: form.username.trim(),
      email: form.email.trim() || null,
      nickname: form.nickname.trim() || null,
      status: form.status,
      roleIds: form.roleIds,
      // 编辑时留空 = 不改密码
      ...(form.password ? { password: form.password } : {}),
    }
    if (editingId.value) {
      await updateUser(editingId.value, payload)
      ElMessage.success('已保存')
    } else {
      await createUser(payload)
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

async function resetPassword(row: UserRow) {
  try {
    const { value } = await ElMessageBox.prompt(`给「${row.username}」设置新密码（至少 6 位）`, '重置密码', {
      inputType: 'password',
      inputPattern: /^.{6,}$/,
      inputErrorMessage: '至少 6 位',
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    })
    await resetUserPassword(row.id, value)
    ElMessage.success('密码已重置')
  } catch {
    // 取消或校验失败都不处理
  }
}

async function remove(row: UserRow) {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '删除用户', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteUser(row.id)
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

onMounted(async () => {
  load()
  try {
    roles.value = await getRoles()
  } catch {
    // 角色加载失败不影响列表
  }
})
</script>

<template>
  <div class="space-y-4">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <el-input
        v-model="query.keyword"
        placeholder="用户名 / 昵称 / 邮箱"
        clearable
        size="small"
        style="width: 220px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-select v-model="query.status" placeholder="全部状态" clearable size="small" style="width: 120px" @change="search">
        <el-option label="启用" :value="1" />
        <el-option label="停用" :value="0" />
      </el-select>
      <el-button size="small" type="primary" @click="search">搜索</el-button>

      <div class="ml-auto flex items-center gap-2">
        <span class="text-xs text-zinc-400">共 {{ total }} 个</span>
        <el-button v-perm="'system:user:create'" size="small" type="primary" @click="openCreate">
          新建用户
        </el-button>
      </div>
    </div>

    <el-table v-loading="loading" :data="rows" border stripe size="small" class="w-full">
      <el-table-column label="用户" min-width="200">
        <template #default="{ row }">
          <span class="font-medium">{{ row.username }}</span>
          <div class="mt-0.5 text-xs text-zinc-400">{{ row.nickname ?? '未填昵称' }}</div>
        </template>
      </el-table-column>

      <el-table-column label="邮箱" min-width="180">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">{{ row.email ?? '-' }}</span>
        </template>
      </el-table-column>

      <el-table-column label="角色" min-width="150">
        <template #default="{ row }">
          <el-tag v-for="code in row.roleCodes" :key="code" size="small" effect="plain" class="mr-1">
            {{ code }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="light">
            {{ row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="最后登录" width="150" align="center">
        <template #default="{ row }">
          <span class="text-xs text-zinc-500">{{ formatTime(row.lastLoginAt) }}</span>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="220" fixed="right" align="center">
        <template #default="{ row }">
          <el-button v-perm="'system:user:update'" link type="primary" size="small" @click="openEdit(row as UserRow)">
            编辑
          </el-button>
          <el-button v-perm="'system:user:update'" link type="warning" size="small" @click="resetPassword(row as UserRow)">
            重置密码
          </el-button>
          <el-button v-perm="'system:user:delete'" link type="danger" size="small" @click="remove(row as UserRow)">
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
        @size-change="search"
      />
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑用户' : '新建用户'" width="520px">
      <div class="space-y-3">
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">用户名</label>
          <el-input v-model="form.username" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">昵称</label>
          <el-input v-model="form.nickname" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">邮箱</label>
          <el-input v-model="form.email" maxlength="128" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">
            密码{{ editingId ? '（留空表示不修改）' : '（至少 6 位）' }}
          </label>
          <el-input v-model="form.password" type="password" show-password />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">角色</label>
          <el-select v-model="form.roleIds" multiple class="w-full" placeholder="选择角色">
            <el-option v-for="role in roles" :key="role.id" :label="`${role.name}（${role.code}）`" :value="role.id" />
          </el-select>
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">状态</label>
          <el-select v-model="form.status" class="w-full">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </div>
      </div>

      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
