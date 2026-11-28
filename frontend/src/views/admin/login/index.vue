<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { BizError } from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'
import { clearDynamicRoutes } from '@/router/dynamic'
// 登录页也属于后台，需要 Element Plus 的深色变量（html.dark 下重写 --el-*）
import 'element-plus/theme-chalk/dark/css-vars.css'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menu = useMenuStore()

const email = ref('admin@watercraft.local')
const password = ref('')
const remember = ref(true)
const loading = ref(false)
const errorMessage = ref('')

const canSubmit = computed(() => email.value.trim().length > 0 && password.value.length > 0)

async function submit() {
  if (!canSubmit.value || loading.value) return
  loading.value = true
  errorMessage.value = ''
  try {
    clearDynamicRoutes(router, menu.reset())
    await auth.login({
      email: email.value.trim(),
      password: password.value,
      remember: remember.value,
    })
    ElMessage.success('登录成功')
    const redirect = route.query.redirect
    await router.replace(typeof redirect === 'string' && redirect ? redirect : '/admin/dashboard')
  } catch (error) {
    errorMessage.value =
      error instanceof BizError ? error.message : '网络异常，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="flex min-h-screen items-center justify-center bg-zinc-50 px-4 dark:bg-zinc-950">
    <div class="w-full max-w-sm">
      <div class="mb-8 text-center">
        <h1 class="text-3xl font-bold tracking-tight">watercraft</h1>
        <p class="mt-2 text-sm text-zinc-500">清水个人站点 · 后台</p>
      </div>

      <form
        class="space-y-4 rounded-xl border border-zinc-200 bg-white p-6 shadow-sm dark:border-zinc-800 dark:bg-zinc-900"
        @submit.prevent="submit"
      >
        <div>
          <label class="mb-1.5 block text-xs font-medium text-zinc-500">邮箱或用户名</label>
          <el-input v-model="email" placeholder="admin@watercraft.local" size="large" clearable />
        </div>

        <div>
          <label class="mb-1.5 block text-xs font-medium text-zinc-500">密码</label>
          <el-input
            v-model="password"
            type="password"
            placeholder="请输入密码"
            size="large"
            show-password
            @keyup.enter="submit"
          />
        </div>

        <div class="flex items-center justify-between">
          <el-checkbox v-model="remember">记住我</el-checkbox>
          <span class="text-xs text-zinc-400">默认账号 admin / 123456</span>
        </div>

        <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" show-icon />

        <el-button
          type="primary"
          size="large"
          class="w-full"
          :loading="loading"
          :disabled="!canSubmit"
          native-type="submit"
        >
          登录
        </el-button>
      </form>

      <p class="mt-6 text-center text-xs text-zinc-400">
        <RouterLink to="/" class="hover:text-zinc-600">← 回到首页</RouterLink>
      </p>
    </div>
  </div>
</template>
