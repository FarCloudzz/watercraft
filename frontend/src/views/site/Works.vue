<script setup lang="ts">
import { Motion } from 'motion-v'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import { responsiveImage, type ResponsiveImage } from '@/utils/image'

interface Project {
  title: string
  summary: string
  cover: ResponsiveImage
  tags: string[]
  status: '进行中' | '已归档'
  repo?: string
}

/**
 * 手写数据，等 M5 把 work_item 表接上后改成接口读。
 * 这里只放真实存在的项目，不编造。
 */
const projects: Project[] = [
  {
    title: 'watercraft',
    summary:
      '正在重构的个人站点：博客 + 知识库 + 作品集 + 后台管理。前后端分离，从零重写。',
    cover: responsiveImage('data2'),
    tags: ['Vue 3', 'TypeScript', 'Spring Boot', 'PostgreSQL', 'MyBatis-Plus'],
    status: '进行中',
    repo: 'https://github.com/FarCloudzz/watercraft',
  },
  {
    title: 'waterWiki（上一代）',
    summary:
      'watercraft 的前身：一个 Vue 3 单页 demo，视觉语言（极光背景、磁吸 Dock、3D 卡片）都是从它继承下来的。',
    cover: responsiveImage('art2'),
    tags: ['Vue 3', 'Vite', 'Element Plus', 'Tailwind'],
    status: '已归档',
  },
]
</script>

<template>
  <AuroraBackground>
    <Motion
      as="div"
      :initial="{ opacity: 0, y: 40, filter: 'blur(10px)' }"
      :while-in-view="{ opacity: 1, y: 0, filter: 'blur(0px)' }"
      :transition="{ delay: 0.2, duration: 0.8, ease: 'easeInOut' }"
      class="relative z-10 mx-auto w-full max-w-5xl px-4 pb-24 pt-16"
    >
      <header class="mb-10 text-center">
        <h1 class="text-3xl font-bold tracking-tight sm:text-4xl">个人作品</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">写过的、正在写的</p>
      </header>

      <div class="grid gap-6 sm:grid-cols-2">
        <article
          v-for="project in projects"
          :key="project.title"
          class="group flex flex-col overflow-hidden rounded-2xl border border-black/[0.08] bg-white/70 shadow-sm backdrop-blur transition hover:-translate-y-1 hover:shadow-xl dark:border-white/[0.12] dark:bg-zinc-900/70"
        >
          <div class="aspect-video overflow-hidden">
            <img
              :src="project.cover.src"
              :srcset="project.cover.srcset"
              sizes="(min-width: 640px) 45vw, 90vw"
              :alt="project.title"
              loading="lazy"
              decoding="async"
              class="h-full w-full object-cover transition-transform duration-700 group-hover:scale-105"
            />
          </div>

          <div class="flex flex-1 flex-col p-5">
            <div class="mb-2 flex items-center justify-between gap-2">
              <h2 class="text-lg font-semibold">{{ project.title }}</h2>
              <span
                class="shrink-0 rounded-full px-2.5 py-0.5 text-xs"
                :class="
                  project.status === '进行中'
                    ? 'bg-emerald-100 text-emerald-700 dark:bg-emerald-500/15 dark:text-emerald-300'
                    : 'bg-zinc-100 text-zinc-600 dark:bg-zinc-500/15 dark:text-zinc-300'
                "
              >
                {{ project.status }}
              </span>
            </div>

            <p class="mb-4 flex-1 text-sm leading-relaxed text-zinc-500 dark:text-zinc-400">
              {{ project.summary }}
            </p>

            <div class="mb-4 flex flex-wrap gap-1.5">
              <span
                v-for="tag in project.tags"
                :key="tag"
                class="rounded-md bg-black/[0.06] px-2 py-0.5 text-[11px] text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300"
              >
                {{ tag }}
              </span>
            </div>

            <a
              v-if="project.repo"
              :href="project.repo"
              target="_blank"
              rel="noreferrer noopener"
              class="text-sm text-zinc-600 underline underline-offset-4 hover:text-zinc-900 dark:text-zinc-400 dark:hover:text-white"
            >
              查看仓库 →
            </a>
          </div>
        </article>
      </div>

      <p class="mt-10 text-center text-xs text-zinc-400 dark:text-zinc-500">更多作品整理中</p>
    </Motion>
  </AuroraBackground>
</template>
