<script setup lang="ts">
import SiteDock from '@/components/biz/SiteDock.vue'
</script>

<template>
  <div class="relative min-h-screen">
    <!-- 悬浮 Dock：视觉上是老项目的那条，行为上是真正的导航 -->
    <div class="pointer-events-none fixed inset-x-0 top-0 z-50 flex justify-center pt-4">
      <div class="pointer-events-auto">
        <SiteDock />
      </div>
    </div>

    <RouterView />

    <footer
      class="relative z-10 border-t border-black/5 bg-white/50 py-4 text-center text-xs text-zinc-500 backdrop-blur dark:border-white/10 dark:bg-black/30 dark:text-zinc-400"
    >
      © 2026 清水 · watercraft
    </footer>
  </div>
</template>
