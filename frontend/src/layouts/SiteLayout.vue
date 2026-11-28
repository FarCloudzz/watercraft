<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from '@/components/biz/SiteHeader.vue'

const route = useRoute()

/**
 * 首页是全屏开场页（无 header/footer），不套卡片，直接铺满整屏。
 * 其余页面统一装进一个居中的卡片里：
 *   - header 的背景条不再横贯整个窗口，而是和内容一样宽
 *   - 卡片外露出浅灰底，形成「应用窗口」的层次
 */
const isSplash = computed(() => !!route.meta.hideHeader && !!route.meta.hideFooter)
const showHeader = computed(() => !route.meta.hideHeader)
const showFooter = computed(() => !route.meta.hideFooter)
const isFixedViewport = computed(() => !!route.meta.fixedViewport)
</script>

<template>
  <div v-if="isSplash" class="min-h-svh">
    <RouterView />
  </div>

  <div v-else class="min-h-svh bg-zinc-100 pb-3 pl-3 pr-3 dark:bg-zinc-900 sm:pb-4 sm:pl-4 sm:pr-4 lg:pb-6 lg:pl-6 lg:pr-6">
    <!--
      顶部不留白：header 是 sticky 的，若卡片上方有间隙，吸顶后会「浮」在卡片外。
      圆角放在 header / footer 自己身上，卡片本身不开 overflow-hidden（会破坏 sticky）。
    -->
    <div
      class="mx-auto flex w-full max-w-6xl flex-col bg-white dark:bg-zinc-950 sm:min-h-[calc(100svh-2rem)] sm:rounded-2xl sm:border sm:border-black/10 sm:shadow-xl dark:sm:border-white/10"
      :class="isFixedViewport ? 'lg:h-[calc(100svh-3rem)]' : 'lg:min-h-[calc(100svh-3rem)]'"
    >
      <SiteHeader v-if="showHeader" class="sm:rounded-t-2xl" />

      <div class="flex min-h-0 flex-1 flex-col overflow-hidden bg-zinc-50 dark:bg-zinc-950">
        <RouterView />
      </div>

      <footer
        v-if="showFooter"
        class="shrink-0 border-t border-black/5 bg-white px-4 py-3 text-center text-xs text-zinc-500 dark:border-white/10 dark:bg-zinc-950 dark:text-zinc-400 sm:rounded-b-2xl"
      >
        © 2026 清水 · watercraft
      </footer>
    </div>
  </div>
</template>
