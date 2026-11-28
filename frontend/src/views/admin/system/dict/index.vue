<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createDictItem,
  createDictType,
  deleteDictItem,
  deleteDictType,
  getDictItems,
  getDictTypes,
  updateDictItem,
  updateDictType,
  type DictItemRow,
  type DictTypeRow,
} from '@/api/dict'
import { BizError } from '@/api/http'

/**
 * 字典管理：左边类型、右边该类型的条目。
 *
 * 字典是"下拉框的数据源"，所以删除类型会把条目一起软删，避免留下孤儿条目。
 */
const types = ref<DictTypeRow[]>([])
const items = ref<DictItemRow[]>([])
const activeCode = ref('')
const loadingTypes = ref(false)
const loadingItems = ref(false)

const typeDialog = ref(false)
const itemDialog = ref(false)
const saving = ref(false)
const editingTypeId = ref<number | null>(null)
const editingItemId = ref<number | null>(null)

const typeForm = reactive({ typeCode: '', typeName: '', remark: '' })
const itemForm = reactive({ label: '', value: '', sort: 0, cssClass: '' })

async function loadTypes() {
  loadingTypes.value = true
  try {
    types.value = await getDictTypes()
    if (!activeCode.value && types.value.length > 0) {
      activeCode.value = types.value[0].typeCode
    }
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '类型加载失败')
  } finally {
    loadingTypes.value = false
  }
}

async function loadItems() {
  if (!activeCode.value) {
    items.value = []
    return
  }
  loadingItems.value = true
  try {
    items.value = await getDictItems(activeCode.value)
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '条目加载失败')
  } finally {
    loadingItems.value = false
  }
}

function selectType(row: DictTypeRow) {
  activeCode.value = row.typeCode
  loadItems()
}

function openTypeDialog(row?: DictTypeRow) {
  editingTypeId.value = row?.id ?? null
  typeForm.typeCode = row?.typeCode ?? ''
  typeForm.typeName = row?.typeName ?? ''
  typeForm.remark = row?.remark ?? ''
  typeDialog.value = true
}

async function saveType() {
  if (!typeForm.typeCode.trim() || !typeForm.typeName.trim()) {
    ElMessage.warning('编码与名称都不能为空')
    return
  }
  saving.value = true
  try {
    const payload = {
      typeCode: typeForm.typeCode.trim(),
      typeName: typeForm.typeName.trim(),
      remark: typeForm.remark.trim() || null,
    }
    if (editingTypeId.value) {
      await updateDictType(editingTypeId.value, payload)
      ElMessage.success('已保存')
    } else {
      await createDictType(payload)
      ElMessage.success('已创建')
    }
    typeDialog.value = false
    await loadTypes()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeType(row: DictTypeRow) {
  try {
    await ElMessageBox.confirm(
      `删除类型「${row.typeName}」会连同它下面的 ${row.itemCount} 个条目一起删除，确定吗？`,
      '删除字典类型',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
  } catch {
    return
  }
  try {
    await deleteDictType(row.id)
    ElMessage.success('已删除')
    if (activeCode.value === row.typeCode) activeCode.value = ''
    await loadTypes()
    await loadItems()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

function openItemDialog(row?: DictItemRow) {
  editingItemId.value = row?.id ?? null
  itemForm.label = row?.label ?? ''
  itemForm.value = row?.value ?? ''
  itemForm.sort = row?.sort ?? 0
  itemForm.cssClass = row?.cssClass ?? ''
  itemDialog.value = true
}

async function saveItem() {
  if (!itemForm.label.trim() || !itemForm.value.trim()) {
    ElMessage.warning('标签与值都不能为空')
    return
  }
  saving.value = true
  try {
    const payload = {
      label: itemForm.label.trim(),
      value: itemForm.value.trim(),
      sort: Number(itemForm.sort) || 0,
      cssClass: itemForm.cssClass.trim() || null,
    }
    if (editingItemId.value) {
      await updateDictItem(editingItemId.value, payload)
      ElMessage.success('已保存')
    } else {
      await createDictItem(activeCode.value, payload)
      ElMessage.success('已创建')
    }
    itemDialog.value = false
    await loadItems()
    await loadTypes()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeItem(row: DictItemRow) {
  try {
    await ElMessageBox.confirm(`确定删除条目「${row.label}」吗？`, '删除条目', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteDictItem(row.id)
    ElMessage.success('已删除')
    await loadItems()
    await loadTypes()
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '删除失败')
  }
}

onMounted(async () => {
  await loadTypes()
  await loadItems()
})
</script>

<template>
  <div class="grid gap-3 lg:grid-cols-[320px_minmax(0,1fr)]">
    <!-- 类型 -->
    <section class="rounded-lg border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <header class="flex items-center gap-2 border-b border-zinc-200 px-3 py-2 dark:border-zinc-800">
        <span class="text-sm font-medium">字典类型</span>
        <el-button v-perm="'system:dict:create'" size="small" class="ml-auto" @click="openTypeDialog()">
          新增
        </el-button>
      </header>

      <div v-loading="loadingTypes" class="max-h-[70vh] overflow-y-auto p-2">
        <button
          v-for="type in types"
          :key="type.id"
          type="button"
          class="mb-1 w-full rounded px-2.5 py-2 text-left transition"
          :class="
            activeCode === type.typeCode
              ? 'bg-sky-50 text-sky-700 dark:bg-sky-500/15 dark:text-sky-300'
              : 'hover:bg-black/[0.03] dark:hover:bg-white/[0.06]'
          "
          @click="selectType(type)"
        >
          <div class="flex items-center gap-2">
            <span class="text-sm font-medium">{{ type.typeName }}</span>
            <span class="text-[11px] text-zinc-400">{{ type.typeCode }}</span>
            <span class="ml-auto text-[11px] text-zinc-400">{{ type.itemCount }}</span>
          </div>
          <div class="mt-1 flex gap-2 text-[11px]">
            <span
              v-perm="'system:dict:update'"
              class="text-zinc-400 hover:text-sky-600"
              @click.stop="openTypeDialog(type)"
            >
              编辑
            </span>
            <span
              v-perm="'system:dict:delete'"
              class="text-zinc-400 hover:text-red-500"
              @click.stop="removeType(type)"
            >
              删除
            </span>
          </div>
        </button>
      </div>
    </section>

    <!-- 条目 -->
    <section class="rounded-lg border border-zinc-200 bg-white dark:border-zinc-800 dark:bg-zinc-900">
      <header class="flex items-center gap-2 border-b border-zinc-200 px-3 py-2 dark:border-zinc-800">
        <span class="text-sm font-medium">
          条目{{ activeCode ? `（${activeCode}）` : '' }}
        </span>
        <el-button
          v-perm="'system:dict:create'"
          size="small"
          class="ml-auto"
          :disabled="!activeCode"
          @click="openItemDialog()"
        >
          新增条目
        </el-button>
      </header>

      <el-table v-loading="loadingItems" :data="items" border size="small" class="w-full">
        <el-table-column prop="label" label="标签" min-width="140" />
        <el-table-column prop="value" label="值" min-width="120" />
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="样式" width="120" align="center">
          <template #default="{ row }">
            <span class="text-xs text-zinc-500">{{ row.cssClass ?? '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" align="center">
          <template #default="{ row }">
            <el-button v-perm="'system:dict:update'" link type="primary" size="small" @click="openItemDialog(row as DictItemRow)">
              编辑
            </el-button>
            <el-button v-perm="'system:dict:delete'" link type="danger" size="small" @click="removeItem(row as DictItemRow)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <!-- 类型对话框 -->
    <el-dialog v-model="typeDialog" :title="editingTypeId ? '编辑类型' : '新增类型'" width="460px">
      <div class="space-y-3">
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">编码（英文，唯一）</label>
          <el-input v-model="typeForm.typeCode" :disabled="!!editingTypeId" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">名称</label>
          <el-input v-model="typeForm.typeName" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">备注</label>
          <el-input v-model="typeForm.remark" maxlength="255" />
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="typeDialog = false">取消</el-button>
        <el-button size="small" type="primary" :loading="saving" @click="saveType">保存</el-button>
      </template>
    </el-dialog>

    <!-- 条目对话框 -->
    <el-dialog v-model="itemDialog" :title="editingItemId ? '编辑条目' : '新增条目'" width="460px">
      <div class="space-y-3">
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">标签（显示给人看的）</label>
          <el-input v-model="itemForm.label" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">值（程序里用的）</label>
          <el-input v-model="itemForm.value" maxlength="64" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">排序</label>
          <el-input-number v-model="itemForm.sort" :min="0" :max="999" class="w-full" />
        </div>
        <div class="space-y-1">
          <label class="text-xs text-zinc-500">样式类（可空）</label>
          <el-input v-model="itemForm.cssClass" maxlength="32" placeholder="例如 success" />
        </div>
      </div>
      <template #footer>
        <el-button size="small" @click="itemDialog = false">取消</el-button>
        <el-button size="small" type="primary" :loading="saving" @click="saveItem">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
