<script setup lang="ts">
import { Motion } from 'motion-v'
import { useRouter } from 'vue-router'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import ShimmerButton from '@/components/ui/ShimmerButton/ShimmerButton.vue'

const router = useRouter()
</script>

<template>
  <!-- 顶部 header 占了 64px 文档流高度，这里要减掉，否则首屏会多出一条滚动条 -->
  <AuroraBackground class="min-h-[calc(100vh-4rem)]">
    <Motion
      as="div"
      :initial="{ opacity: 0, y: 40, filter: 'blur(10px)' }"
      :while-in-view="{ opacity: 1, y: 0, filter: 'blur(0px)' }"
      :transition="{ delay: 0.2, duration: 0.8, ease: 'easeInOut' }"
      class="relative z-10 flex flex-col items-center gap-5 px-4"
    >
      <h1
        class="text-center text-4xl font-bold tracking-tight text-slate-900 sm:text-7xl dark:text-white"
        style="font-family: SimSun, '宋体', serif"
      >
        一日相思十二时
      </h1>

      <p class="text-sm text-zinc-500 dark:text-zinc-400">
        清水 · 博客 / 知识库 / 作品集
      </p>

      <ShimmerButton
        class="mt-4 shadow-2xl"
        shimmer-size="2px"
        @click="router.push({ name: 'catalog' })"
      >
        <span
          class="whitespace-pre-wrap text-center text-sm font-medium leading-none tracking-tight text-white lg:text-base"
          style="font-family: SimSun, '宋体', serif"
        >
          你来啦
        </span>
      </ShimmerButton>
    </Motion>
  </AuroraBackground>
</template>
