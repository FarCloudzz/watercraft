<script setup lang="ts">
import { computed } from 'vue'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'

const auth = useAuthStore()
const menu = useMenuStore()

const stats = computed(() => [
  { label: '可见菜单', value: String(menu.leafMenus.length) },
  { label: '权限码', value: String(auth.permissions.size) },
  { label: '角色', value: [...auth.roles].join(' / ') || '—' },
])
</script>

<template>
  <div class="space-y-5">
    <div class="rounded-xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900">
      <h2 class="text-lg font-semibold">你好，{{ auth.displayName }}</h2>
      <p class="mt-1 text-sm text-zinc-500">
        侧边栏的每一项都来自数据库的 <code class="rounded bg-zinc-100 px-1 py-0.5 text-xs dark:bg-zinc-800">sys_menu</code>，
        在「系统管理 → 菜单管理」里改完立刻生效。
      </p>
    </div>

    <div class="grid gap-4 sm:grid-cols-3">
      <div
        v-for="item in stats"
        :key="item.label"
        class="rounded-xl border border-zinc-200 bg-white p-5 dark:border-zinc-800 dark:bg-zinc-900"
      >
        <p class="text-xs text-zinc-500">{{ item.label }}</p>
        <p class="mt-2 text-2xl font-semibold tracking-tight">{{ item.value }}</p>
      </div>
    </div>

    <div class="rounded-xl border border-zinc-200 bg-white p-6 dark:border-zinc-800 dark:bg-zinc-900">
      <h3 class="text-sm font-medium">M1 待完成</h3>
      <ul class="mt-3 space-y-2 text-sm text-zinc-600 dark:text-zinc-400">
        <li>· 用户 / 角色 / 字典 / 日志管理页（M5）</li>
        <li>· 内容域：文章、词条、生活记录、作品（M2–M4）</li>
        <li>· 站点前台迁移（M3）</li>
      </ul>
    </div>
  </div>
</template>
