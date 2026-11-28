<script setup lang="ts">
import SiteDock from '@/components/biz/SiteDock.vue'
</script>

<template>
  <!-- pb-24 给底部悬浮 Dock 留位置，否则页脚会被盖住 -->
  <div class="relative min-h-screen pb-24">
    <!--
      悬浮 Dock 放在**底部**：
        - 手机上顶部居中对单手操作够不着，底部才是拇指区
        - 页面顶部因此不需要再留出避让空间，内容可以往上提
      pb 里加上 env(safe-area-inset-bottom)，iPhone 的 home indicator 不会压住图标。
    -->
    <div
      class="pointer-events-none fixed inset-x-0 bottom-0 z-50 flex justify-center pb-[calc(1rem+env(safe-area-inset-bottom))]"
    >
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
