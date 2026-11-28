<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, updateProfile } from '@/api/profile'
import { BizError } from '@/api/http'
import ImageUploader from '@/components/biz/ImageUploader.vue'

/**
 * 站点资料（关于页的头部信息）。
 *
 * socials 在库里是 jsonb 对象，这里用「键值对行」来编辑：
 * 键是展示名（GitHub / 邮箱 / 本站源码），值是链接或地址。
 */
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  displayName: '',
  headline: '',
  avatarUrl: '',
  bioMd: '',
  resumeMd: '',
})

/** 键值对行；保存时收集成对象，空行忽略 */
const socialRows = ref<Array<{ key: string; value: string }>>([])

function addSocial() {
  socialRows.value.push({ key: '', value: '' })
}

function removeSocial(index: number) {
  socialRows.value.splice(index, 1)
}

async function load() {
  loading.value = true
  try {
    const profile = await getProfile()
    form.displayName = profile.displayName
    form.headline = profile.headline ?? ''
    form.avatarUrl = profile.avatarUrl ?? ''
    form.bioMd = profile.bioMd
    form.resumeMd = profile.resumeMd
    socialRows.value = Object.entries(profile.socials).map(([key, value]) => ({ key, value }))
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '加载失败')
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!form.displayName.trim()) {
    ElMessage.warning('显示名不能为空')
    return
  }
  const socials: Record<string, string> = {}
  for (const row of socialRows.value) {
    if (row.key.trim() && row.value.trim()) socials[row.key.trim()] = row.value.trim()
  }

  saving.value = true
  try {
    await updateProfile({
      displayName: form.displayName.trim(),
      headline: form.headline.trim() || null,
      avatarUrl: form.avatarUrl.trim() || null,
      bioMd: form.bioMd,
      resumeMd: form.resumeMd,
      socials,
    })
    ElMessage.success('已保存，前台刷新后生效')
  } catch (error) {
    ElMessage.error(error instanceof BizError ? error.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div v-loading="loading" class="space-y-3">
    <div class="flex flex-wrap items-center gap-2 rounded-lg border border-zinc-200 bg-white px-3 py-2 dark:border-zinc-800 dark:bg-zinc-900">
      <span class="text-sm font-medium">关于我</span>
      <span class="text-xs text-zinc-400">这些内容显示在前台「关于」页</span>
      <div class="ml-auto">
        <el-button size="small" type="primary" :loading="saving" @click="save">保存</el-button>
      </div>
    </div>

    <div class="grid gap-3 rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900 md:grid-cols-2">
      <div class="space-y-1">
        <label class="text-xs text-zinc-500">显示名</label>
        <el-input v-model="form.displayName" maxlength="50" />
      </div>
      <div class="space-y-1">
        <label class="text-xs text-zinc-500">一句话副标题（关于页标题下那行）</label>
        <el-input v-model="form.headline" maxlength="100" />
      </div>
      <div class="space-y-1 md:col-span-2">
        <label class="text-xs text-zinc-500">头像</label>
        <ImageUploader v-model="form.avatarUrl" />
      </div>
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <label class="text-xs text-zinc-500">简介（Markdown，显示在简历上方）</label>
      <textarea
        v-model="form.bioMd"
        rows="5"
        class="mt-1 w-full resize-y rounded border border-zinc-200 bg-transparent p-2 font-mono text-[13px] leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
      />
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <label class="text-xs text-zinc-500">简历（Markdown，暂时只存不用，前台仍显示写好的时间线）</label>
      <textarea
        v-model="form.resumeMd"
        rows="8"
        class="mt-1 w-full resize-y rounded border border-zinc-200 bg-transparent p-2 font-mono text-[13px] leading-relaxed outline-none focus:border-sky-400 dark:border-zinc-700"
      />
    </div>

    <div class="rounded-lg border border-zinc-200 bg-white p-3 dark:border-zinc-800 dark:bg-zinc-900">
      <div class="mb-2 flex items-center gap-2">
        <label class="text-xs text-zinc-500">联系方式（键显示成标签，值是链接或邮箱）</label>
        <el-button size="small" class="ml-auto" @click="addSocial">添加一行</el-button>
      </div>

      <div v-if="socialRows.length === 0" class="py-4 text-center text-xs text-zinc-400">
        还没有联系方式
      </div>

      <div v-for="(row, index) in socialRows" :key="index" class="mb-2 flex items-center gap-2">
        <el-input v-model="row.key" size="small" placeholder="GitHub" style="width: 160px" />
        <el-input v-model="row.value" size="small" placeholder="https://github.com/xxx" />
        <el-button size="small" type="danger" link @click="removeSocial(index)">删除</el-button>
      </div>
    </div>
  </div>
</template>
