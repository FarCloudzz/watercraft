<script setup lang="ts">
import SiteHeader from '@/components/biz/SiteHeader.vue'
</script>

<template>
  <div class="relative min-h-screen">
    <!-- 顶部导航随文档流（sticky），不遮挡内容，也不需要页面预留底部空间 -->
    <SiteHeader />

    <RouterView />

    <footer
      class="relative z-10 border-t border-black/5 bg-white/50 py-4 text-center text-xs text-zinc-500 backdrop-blur dark:border-white/10 dark:bg-black/30 dark:text-zinc-400"
    >
      © 2026 清水 · watercraft
    </footer>
  </div>
</template>
