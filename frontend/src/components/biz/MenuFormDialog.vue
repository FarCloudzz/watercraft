<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import EpIcon from '@/components/biz/EpIcon.vue'
import { BizError } from '@/api/http'
import { createMenu, updateMenu } from '@/api/menu'
import type { DictItem, MenuCommand, MenuEditable } from '@/types/models'

const props = defineProps<{
  modelValue: boolean
  /** 为 null 表示新增 */
  editing: MenuEditable | null
  /** 新增子项时预设的父级；根级为 0 */
  defaultParentId: number
  parentOptions: { id: number; label: string }[]
  iconOptions: DictItem[]
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  saved: []
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value),
})

const submitting = ref(false)
const errorMessage = ref('')

function blank(): MenuCommand {
  return {
    parentId: props.defaultParentId,
    name: '',
    comName: null,
    path: '',
    component: null,
    icon: null,
    type: 1,
    access: null,
    isShow: 1,
    orderNum: 0,
  }
}

const form = reactive<MenuCommand>(blank())

function fill() {
  errorMessage.value = ''
  const node = props.editing
  if (node) {
    Object.assign(form, {
      parentId: node.parentId,
      name: node.name,
      comName: node.comName,
      path: node.path,
      component: node.component,
      icon: node.icon,
      type: node.type,
      access: node.access,
      isShow: node.isShow,
      orderNum: node.orderNum,
    })
  } else {
    Object.assign(form, blank())
  }
}

watch(
  () => props.modelValue,
  (open) => {
    if (open) fill()
  },
)

async function submit() {
  if (!form.name.trim()) {
    errorMessage.value = '菜单名称不能为空'
    return
  }
  submitting.value = true
  errorMessage.value = ''
  try {
    const payload: MenuCommand = {
      ...form,
      name: form.name.trim(),
      path: (form.path ?? '').trim(),
      comName: form.comName?.trim() || null,
      component: form.component?.trim() || null,
      access: form.access?.trim() || null,
    }
    if (props.editing) {
      await updateMenu(props.editing.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createMenu(payload)
      ElMessage.success('新增成功')
    }
    emit('saved')
    visible.value = false
  } catch (error) {
    errorMessage.value = error instanceof BizError ? error.message : '保存失败，请稍后重试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="editing ? '编辑菜单' : '新增菜单'"
    width="560px"
    destroy-on-close
  >
    <el-form label-width="92px" label-position="right">
      <el-form-item label="父菜单">
        <el-select v-model="form.parentId" placeholder="选择父级" class="w-full">
          <el-option
            v-for="option in parentOptions"
            :key="option.id"
            :label="option.label"
            :value="option.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="类型">
        <el-radio-group v-model="form.type">
          <el-radio :value="0">目录</el-radio>
          <el-radio :value="1">菜单</el-radio>
          <el-radio :value="2">按钮</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="名称" required>
        <el-input v-model="form.name" placeholder="如：菜单管理" />
      </el-form-item>

      <template v-if="form.type !== 2">
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="如：/admin/system/menu" />
        </el-form-item>

        <el-form-item label="路由名称">
          <el-input v-model="form.comName" placeholder="如：systemMenu（用于命名路由）" />
        </el-form-item>

        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="如：admin/system/menu/index" />
        </el-form-item>

        <el-form-item label="图标">
          <el-select v-model="form.icon" placeholder="选择图标" clearable filterable class="w-full">
            <el-option
              v-for="icon in iconOptions"
              :key="icon.value"
              :label="icon.value"
              :value="icon.value"
            >
              <span class="flex items-center gap-2">
                <EpIcon :name="icon.value" :size="14" />
                <span>{{ icon.value }}</span>
              </span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="排序">
          <el-input-number v-model="form.orderNum" :min="0" :max="9999" controls-position="right" />
        </el-form-item>

        <el-form-item label="是否显示">
          <el-switch v-model="form.isShow" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </template>

      <el-form-item label="权限码">
        <el-input v-model="form.access" placeholder="如：system:menu:create（按钮必填）" />
      </el-form-item>

      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" show-icon />
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>
