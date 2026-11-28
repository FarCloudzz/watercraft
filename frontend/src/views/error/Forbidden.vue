<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <main class="flex min-h-screen flex-col items-center justify-center gap-6 px-6 text-center">
    <p class="text-7xl font-bold tracking-tighter text-muted-foreground/40">403</p>
    <h1 class="text-xl font-semibold">没有访问权限</h1>
    <p class="max-w-sm text-sm text-muted-foreground">
      当前账号缺少这个页面所需的权限码，请联系管理员分配角色。
    </p>
    <div class="flex gap-3">
      <el-button @click="router.back()">返回上一页</el-button>
      <el-button type="primary" @click="router.push('/admin/dashboard')">回后台首页</el-button>
    </div>
  </main>
</template>
