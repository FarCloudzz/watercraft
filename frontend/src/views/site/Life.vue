<script setup lang="ts">
import { Motion } from 'motion-v'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'

/**
 * 生活记录：先做一面照片墙。
 *
 * 内容后续由 `life_moment` 表驱动（M5 后台可编辑），
 * 现在用仓库里已有的图片占位，不编造文案。
 */
const photos = [
  { src: '/images/photo1.jpg', alt: '生活记录 1' },
  { src: '/images/dog.jpg', alt: '生活记录 2' },
  { src: '/images/me2.jpg', alt: '生活记录 3' },
  { src: '/images/wiki1.jpg', alt: '生活记录 4' },
  { src: '/images/self2.jpg', alt: '生活记录 5' },
  { src: '/images/art2.jpg', alt: '生活记录 6' },
  { src: '/images/me3.jpg', alt: '生活记录 7' },
  { src: '/images/data1.jpg', alt: '生活记录 8' },
]
</script>

<template>
  <AuroraBackground>
    <Motion
      as="div"
      :initial="{ opacity: 0, y: 40, filter: 'blur(10px)' }"
      :while-in-view="{ opacity: 1, y: 0, filter: 'blur(0px)' }"
      :transition="{ delay: 0.2, duration: 0.8, ease: 'easeInOut' }"
      class="relative z-10 mx-auto w-full max-w-6xl px-4 pb-24 pt-28"
    >
      <header class="mb-10 text-center">
        <h1 class="text-3xl font-bold tracking-tight sm:text-4xl">生活记录</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          一些没有主题的照片
        </p>
      </header>

      <div class="columns-1 gap-4 sm:columns-2 lg:columns-3">
        <figure
          v-for="(photo, index) in photos"
          :key="photo.src"
          class="group mb-4 break-inside-avoid overflow-hidden rounded-xl border border-black/[0.06] shadow-sm dark:border-white/[0.1]"
          :class="index % 3 === 0 ? 'aspect-[4/5]' : index % 3 === 1 ? 'aspect-[4/3]' : 'aspect-square'"
        >
          <img
            :src="photo.src"
            :alt="photo.alt"
            loading="lazy"
            class="h-full w-full object-cover transition-transform duration-700 group-hover:scale-[1.03]"
          />
        </figure>
      </div>

      <div
        class="mt-10 rounded-xl border border-dashed border-zinc-300 p-6 text-center text-xs text-zinc-400 dark:border-zinc-700 dark:text-zinc-500"
      >
        3D 模型展示与时间线会在 M4 接上（模型按约定走外链，不放进仓库）
      </div>
    </Motion>
  </AuroraBackground>
</template>
