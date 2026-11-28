<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from '@/components/biz/SiteHeader.vue'

const route = useRoute()

/**
 * 首页是全屏开场页，由路由 meta 关掉顶部导航。
 * 用 meta 而不是写死 path 判断，以后别的页面想全屏也不改这里。
 */
const showHeader = computed(() => !route.meta.hideHeader)
</script>

<template>
  <div class="relative min-h-screen">
    <SiteHeader v-if="showHeader" />

    <RouterView />

    <footer
      class="relative z-10 border-t border-black/5 bg-white/50 py-4 text-center text-xs text-zinc-500 backdrop-blur dark:border-white/10 dark:bg-black/30 dark:text-zinc-400"
    >
      © 2026 清水 · watercraft
    </footer>
  </div>
</template>
