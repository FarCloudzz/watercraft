<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from '@/components/biz/SiteHeader.vue'

const route = useRoute()

/**
 * 首页是全屏开场页：由路由 meta 关掉 header 与 footer，高度锁死一屏。
 * 用 meta 而不是写死 path，以后别的页面想要全屏也不改这里。
 */
const showHeader = computed(() => !route.meta.hideHeader)
const showFooter = computed(() => !route.meta.hideFooter)
</script>

<template>
  <!--
    min-h-svh 而不是 min-h-screen：100vh 在手机上按「工具栏收起后」的高度算，
    会多出一截可滚动区域；svh 是「当前可见高度」，才能真正做到一屏不滚动。
  -->
  <div class="relative min-h-svh">
    <SiteHeader v-if="showHeader" />

    <RouterView />

    <footer
      v-if="showFooter"
      class="relative z-10 border-t border-black/5 bg-white/50 py-4 text-center text-xs text-zinc-500 backdrop-blur dark:border-white/10 dark:bg-black/30 dark:text-zinc-400"
    >
      © 2026 清水 · watercraft
    </footer>
  </div>
</template>
