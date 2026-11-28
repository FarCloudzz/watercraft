<script setup lang="ts">
import { Motion } from 'motion-v'
import { ArrowRight, FolderOpened, Link, Message } from '@element-plus/icons-vue'
import type { Component } from 'vue'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import ExpandableGallery from '@/components/ui/ExpandableGallery/ExpandableGallery.vue'
import TracingBeam from '@/components/ui/TracingBeam/TracingBeam.vue'

/**
 * 图集：想换照片就改这里。
 * 用的是 `pnpm images` 生成的 960w WebP（展开时那张会被撑到 ~600px 宽）。
 */
const images = ['/images/me1-960.webp', '/images/me2-960.webp', '/images/me3-960.webp']

/**
 * 简历时间线。
 *
 * 每段只写「做了什么 + 用什么技术」，不编造数字和业绩。
 * 具体职责请按实际情况改 points —— 目前是根据旧版的关键词整理的。
 */
const timeline = [
  {
    period: '2023.7 - 至今',
    role: '高级软件工程师',
    org: 'BYD',
    points: [
      '负责制造执行系统（MES）的功能开发与现场落地，覆盖产线数据采集、工艺参数与设备状态',
      '与 PLC、上位机对接，处理实时数据链路上的异常与恢复',
      '用 Unity3D + Blender 做产线三维可视化，把数据表变成能看的车间模型',
    ],
    tags: ['C#/.NET', 'Java', 'Python', 'SQL Server', 'Unity3D', 'Blender', 'MES', 'PLC'],
  },
  {
    period: '2021.11 - 2022.7',
    role: '固件开发实习生',
    org: 'Intel',
    points: ['FWOS 团队，RTOS / Zephyr 方向的固件开发与驱动调试', '用 Jira 跟进缺陷，参与代码评审'],
    tags: ['RTOS', 'Zephyr', 'C', 'Jira'],
  },
  {
    period: '2021.7 - 2021.10',
    role: '软件开发实习生',
    org: 'Huawei',
    points: ['LTE 协议栈方向的开发与验证', '用 Python 写测试脚本，用 C++ 实现协议流程'],
    tags: ['Python', 'C++', 'LTE'],
  },
  {
    period: '2020.9 - 2023.6',
    role: '软件工程 · 硕士',
    org: '中国科学技术大学',
    points: ['操作系统、计算机网络、编译原理、数据库系统、人工智能'],
    tags: ['硕士'],
  },
  {
    period: '2016.9 - 2020.6',
    role: '水族科学与技术 · 本科',
    org: '华中农业大学',
    points: ['水生生物学、动物学、水产养殖学'],
    tags: ['本科'],
  },
]

/**
 * 联系方式：想改就直接改这里。
 * icon 直接用 EP 图标组件（按需 import，不注册全局）。
 */
interface Contact {
  label: string
  value: string
  href: string
  icon: Component
}

const contacts: Contact[] = [
  {
    label: 'GitHub',
    value: 'FarCloudzz',
    href: 'https://github.com/FarCloudzz',
    icon: Link,
  },
  {
    label: '邮箱',
    value: '15896677856@163.com',
    href: 'mailto:15896677856@163.com',
    icon: Message,
  },
  {
    label: '本站源码',
    value: 'FarCloudzz/watercraft',
    href: 'https://github.com/FarCloudzz/watercraft',
    icon: FolderOpened,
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
      class="relative z-10 mx-auto grid w-full max-w-[1500px] grid-cols-1 gap-8 px-4 pb-20 pt-10 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.25fr)] lg:grid-rows-[auto_1fr] lg:gap-x-12 lg:gap-y-6 lg:px-10"
    >
      <!-- 图集（移动端第一块，桌面端左上） -->
      <div class="lg:col-start-1 lg:row-start-1">
        <ExpandableGallery
          :images="images"
          class="h-[22rem] w-full rounded-2xl shadow-2xl shadow-black/15 sm:h-[26rem] lg:h-[28rem]"
        />
      </div>

      <!-- 简历（移动端第二块，桌面端右列跨两行） -->
      <section class="order-2 lg:order-none lg:col-start-2 lg:row-span-2 lg:row-start-1">
        <header class="mb-6 px-1">
          <h1 class="text-2xl font-bold tracking-tight sm:text-3xl">个人简历</h1>
          <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
            从水产养殖到软件工程，再到智能制造
          </p>
        </header>

        <div
          class="rounded-2xl border border-black/[0.08] bg-white/60 p-6 shadow-xl shadow-black/5 backdrop-blur-xl sm:p-8 dark:border-white/[0.12] dark:bg-zinc-900/60"
        >
          <TracingBeam class="pl-5">
            <div class="space-y-10">
              <article v-for="item in timeline" :key="item.period">
                <div
                  class="mb-2.5 w-fit rounded-full bg-black px-3 py-1 text-xs font-medium text-white dark:bg-white dark:text-black"
                >
                  {{ item.period }}
                </div>

                <h3 class="text-lg font-semibold sm:text-xl">
                  {{ item.role }}
                  <span class="text-zinc-400"> · </span>
                  <span class="text-zinc-600 dark:text-zinc-300">{{ item.org }}</span>
                </h3>

                <ul class="mt-2 space-y-1.5">
                  <li
                    v-for="(point, idx) in item.points"
                    :key="idx"
                    class="flex gap-2 text-[15px] leading-relaxed text-zinc-600 dark:text-zinc-400"
                  >
                    <span class="mt-2 size-1 shrink-0 rounded-full bg-zinc-300 dark:bg-zinc-600" />
                    <span>{{ point }}</span>
                  </li>
                </ul>

                <div class="mt-3.5 flex flex-wrap gap-1.5">
                  <span
                    v-for="tag in item.tags"
                    :key="tag"
                    class="rounded-md bg-black/[0.06] px-2 py-0.5 text-[11px] text-zinc-600 dark:bg-white/[0.08] dark:text-zinc-300"
                  >
                    {{ tag }}
                  </span>
                </div>
              </article>
            </div>
          </TracingBeam>
        </div>
      </section>

      <!-- 联系方式（移动端最后，桌面端左下） -->
      <section
        class="order-3 rounded-2xl border border-black/[0.08] bg-white/70 p-6 shadow-lg shadow-black/5 backdrop-blur-xl lg:order-none lg:col-start-1 lg:row-start-2 lg:self-start dark:border-white/[0.12] dark:bg-zinc-900/70"
      >
        <h2 class="text-xs font-semibold tracking-[0.25em] text-zinc-400">GET IN TOUCH</h2>
        <p class="mt-2 text-sm leading-relaxed text-zinc-600 dark:text-zinc-400">
          有项目想聊、或者只是路过想说句话，都可以找我。
        </p>

        <div class="mt-5 space-y-2">
          <a
            v-for="contact in contacts"
            :key="contact.label"
            :href="contact.href"
            target="_blank"
            rel="noreferrer noopener"
            class="group flex items-center gap-3 rounded-xl border border-black/[0.06] bg-white/60 px-3.5 py-3 transition hover:border-black/20 hover:bg-white dark:border-white/[0.08] dark:bg-white/[0.04] dark:hover:border-white/25 dark:hover:bg-white/[0.08]"
          >
            <component
              :is="contact.icon"
              class="size-[18px] shrink-0 text-zinc-400 group-hover:text-zinc-700 dark:group-hover:text-white"
            />
            <span class="min-w-0 flex-1">
              <span class="block text-[11px] text-zinc-400">{{ contact.label }}</span>
              <span class="block truncate text-sm text-zinc-700 dark:text-zinc-200">
                {{ contact.value }}
              </span>
            </span>
            <ArrowRight
              class="size-3 shrink-0 text-zinc-300 group-hover:text-zinc-500"
            />
          </a>
        </div>
      </section>
    </Motion>
  </AuroraBackground>
</template>
