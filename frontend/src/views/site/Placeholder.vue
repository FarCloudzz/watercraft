<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'

/**
 * 站点占位页。
 *
 * 五个站点栏目（关于 / 生活 / 作品 / Wiki / 博客）在 M3b、M4 里逐步替换成真页面；
 * 先用同一个组件承接，靠路由 meta 描述各自要做什么，避免五份重复文件。
 */
const route = useRoute()

const title = computed(() => (route.meta.title as string) ?? '页面')
const milestone = computed(() => (route.meta.milestone as string) ?? '后续里程碑')
const note = computed(() => (route.meta.note as string) ?? '')
</script>

<template>
  <AuroraBackground>
    <div class="relative z-10 flex flex-col items-center gap-3 px-6 pb-24 pt-10 text-center">
      <p class="text-5xl">🚧</p>
      <h1 class="text-2xl font-semibold sm:text-3xl">{{ title }}</h1>
      <p class="text-sm text-zinc-500 dark:text-zinc-400">
        这个页面会在 <span class="font-medium text-zinc-700 dark:text-zinc-200">{{ milestone }}</span> 完成
      </p>
      <p v-if="note" class="max-w-md text-xs text-zinc-400 dark:text-zinc-500">{{ note }}</p>
      <RouterLink
        to="/catalog"
        class="mt-4 text-sm text-zinc-600 underline underline-offset-4 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-white"
      >
        ← 回到目录
      </RouterLink>
    </div>
  </AuroraBackground>
</template>
