<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <main class="flex min-h-screen flex-col items-center justify-center gap-6 px-6 text-center">
    <p class="text-7xl font-bold tracking-tighter text-muted-foreground/40">404</p>
    <h1 class="text-xl font-semibold">这页还不存在</h1>
    <p class="max-w-sm text-sm text-muted-foreground">
      可能是链接写错了，也可能是对应的功能还没做到。
    </p>
    <el-button type="primary" @click="router.push('/')">回到首页</el-button>
  </main>
</template>
