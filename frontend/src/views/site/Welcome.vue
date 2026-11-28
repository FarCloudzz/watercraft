<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { BizError } from '@/api/http'
import { getHealth } from '@/api/health'
import type { HealthInfo } from '@/types/api'

const loading = ref(false)
const health = ref<HealthInfo | null>(null)
const errorMessage = ref<string | null>(null)

const tagType = computed<'success' | 'danger' | 'info'>(() => {
  if (loading.value) return 'info'
  return health.value?.status === 'UP' ? 'success' : 'danger'
})

const tagText = computed(() => {
  if (loading.value) return '检测中…'
  if (errorMessage.value) return '连接失败'
  return health.value?.status ?? 'UNKNOWN'
})

async function load() {
  loading.value = true
  errorMessage.value = null
  try {
    health.value = await getHealth()
  } catch (error) {
    health.value = null
    errorMessage.value =
      error instanceof BizError ? `${error.code} · ${error.message}` : String(error)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="flex min-h-screen flex-col items-center justify-center gap-8 px-6">
    <header class="text-center">
      <h1 class="text-4xl font-bold tracking-tight sm:text-6xl">watercraft</h1>
      <p class="mt-3 text-sm text-muted-foreground">清水个人站点 · 前端骨架已就绪</p>
    </header>

    <section class="w-full max-w-lg rounded-xl border bg-card p-6 shadow-sm">
      <div class="mb-4 flex items-center justify-between">
        <span class="text-sm font-medium">后端连接</span>
        <el-tag :type="tagType" size="small">{{ tagText }}</el-tag>
      </div>

      <el-alert
        v-if="errorMessage"
        :title="errorMessage"
        type="error"
        :closable="false"
        show-icon
      />

      <dl v-else class="grid grid-cols-[6.5rem_1fr] gap-y-2 text-sm">
        <dt class="text-muted-foreground">应用</dt>
        <dd>{{ health?.application ?? '—' }}</dd>

        <dt class="text-muted-foreground">数据库</dt>
        <dd>{{ health?.database ?? '—' }}</dd>

        <dt class="text-muted-foreground">版本</dt>
        <dd class="truncate" :title="health?.databaseVersion ?? ''">
          {{ health?.databaseVersion ?? '—' }}
        </dd>

        <dt class="text-muted-foreground">表数量</dt>
        <dd>{{ health?.publicTableCount ?? '—' }}</dd>

        <dt class="text-muted-foreground">库时间</dt>
        <dd>{{ health?.databaseTime ?? '—' }}</dd>
      </dl>
    </section>

    <div class="flex items-center gap-3">
      <el-button type="primary" :loading="loading" @click="load">重新检测</el-button>
      <RouterLink to="/admin/dashboard">
        <el-button>进入后台</el-button>
      </RouterLink>
    </div>

    <footer class="text-xs text-muted-foreground">
      M1 已完成：JWT 认证 · 动态菜单 · 菜单管理
    </footer>
  </main>
</template>
