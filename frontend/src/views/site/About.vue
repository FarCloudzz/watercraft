<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Motion } from 'motion-v'
import { getProfile } from '@/api/profile'
import type { SiteProfile } from '@/types/profile'
import { ArrowRight, FolderOpened, Link, Message } from '@element-plus/icons-vue'
import type { Component } from 'vue'
import ExpandableGallery from '@/components/ui/ExpandableGallery/ExpandableGallery.vue'
import TracingBeam from '@/components/ui/TracingBeam/TracingBeam.vue'

/**
 * 图集：想换照片就改这里。
 * 用的是 `pnpm images` 生成的 960w WebP（展开时那张会被撑到 ~600px 宽）。
 */
const fallbackImages = ['/images/me1-960.webp', '/images/me2-960.webp', '/images/me3-960.webp']

/**
 * 简历时间线。
 *
 * 每段只写「做了什么 + 用什么技术」，不编造数字和业绩。
 * 具体职责请按实际情况改 points —— 目前是根据旧版的关键词整理的。
 */
const fallbackTimeline = [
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

/**
 * 站点资料：副标题与联系方式优先用库里的（后台可改），取不到再退回下面写死的这份。
 */
const profile = ref<SiteProfile | null>(null)

onMounted(async () => {
  try {
    profile.value = await getProfile()
  } catch {
    // 接口挂了就用本地兜底内容，页面不能白屏
  }
})

/** 库里的 socials 是键值对；没有协议头的按邮箱处理 */
const contactsFromProfile = computed<Contact[]>(() => {
  const socials = profile.value?.socials ?? {}
  const iconOf = (label: string) => {
    const key = label.toLowerCase()
    if (key.includes('mail') || label.includes('邮')) return Message
    if (key.includes('git')) return Link
    return FolderOpened
  }
  return Object.entries(socials).map(([label, value]) => ({
    label,
    value,
    href: value.includes('://') || value.startsWith('mailto:') ? value : `mailto:${value}`,
    icon: iconOf(label),
  }))
})

const fallbackContacts: Contact[] = [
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

const contacts = computed<Contact[]>(() =>
  contactsFromProfile.value.length > 0 ? contactsFromProfile.value : fallbackContacts,
)

/** 图集：库里有就用库里的（后台可编辑），没有就退回写死的三张 */
const images = computed(() => {
  const fromDb = profile.value?.gallery ?? []
  return fromDb.length > 0 ? fromDb : fallbackImages
})

/** 时间线：库里有就用库里的（后台可编辑），没有就退回下面写死的这份 */
const timeline = computed(() => {
  const fromDb = profile.value?.timeline ?? []
  return fromDb.length > 0 ? fromDb : fallbackTimeline
})

/** 副标题优先用库里的 headline */
const subtitle = computed(() => profile.value?.headline ?? '从水产养殖到软件工程，再到智能制造')
</script>

<template>
  <!-- PC 端要撑满一屏，这个外层必须一起给高度，否则里面 Motion 的 lg:h-full 落空 -->
  <div class="lg:h-full lg:min-h-0">
    <Motion
      as="div"
      :initial="{ opacity: 0, y: 40, filter: 'blur(10px)' }"
      :while-in-view="{ opacity: 1, y: 0, filter: 'blur(0px)' }"
      :transition="{ delay: 0.2, duration: 0.8, ease: 'easeInOut' }"
      class="mx-auto grid w-full max-w-[1352px] grid-cols-1 gap-8 px-4 pb-20 pt-10 lg:h-full lg:min-h-0 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.25fr)] lg:grid-rows-[auto_auto_1fr] lg:gap-x-10 lg:gap-y-6 lg:pb-6 lg:pt-6"
    >
      <!-- 标题：整页居中，跨两列 -->
      <header class="order-1 px-1 text-center lg:order-none lg:col-span-2 lg:row-start-1">
        <h1 class="text-2xl font-bold tracking-tight sm:text-3xl">个人简历</h1>
        <p class="mt-2 text-sm text-zinc-500 dark:text-zinc-400">
          {{ subtitle }}
        </p>
      </header>

      <!-- 图集（移动端第一块，桌面端左上） -->
      <div class="order-2 lg:order-none lg:col-start-1 lg:row-start-2 lg:self-start">
        <ExpandableGallery
          :images="images"
          class="h-[22rem] w-full rounded-2xl shadow-2xl shadow-black/15 sm:h-[26rem] lg:h-[28rem]"
        />
      </div>

      <!-- 简历（移动端第二块，桌面端右列跨两行） -->
      <section class="order-3 lg:order-none lg:col-start-2 lg:row-span-2 lg:row-start-2 lg:flex lg:min-h-0 lg:flex-col">
        <div
          class="rounded-2xl border border-black/[0.08] bg-white/60 p-6 shadow-xl shadow-black/5 backdrop-blur-xl sm:p-8 lg:flex lg:min-h-0 lg:flex-1 lg:flex-col dark:border-white/[0.12] dark:bg-zinc-900/60"
        >
          <!-- 简介：来自 site_profile.bio_md，后端渲染并消毒 -->
          <div
            v-if="profile?.bioHtml"
            class="article-content mb-8 border-b border-black/[0.06] pb-6 text-sm dark:border-white/10"
            v-html="profile.bioHtml"
          />

          <!--
            左边距要给时间轴留出空间：线在容器内 0~20px 处，
            移动端 pl-5(20px) 会让正文正好压在线右边缘上，所以移动端加到 pl-8(32px)。
          -->
          <div class="lg:min-h-0 lg:flex-1 lg:overflow-y-auto lg:overscroll-contain lg:pr-1">
            <TracingBeam class="pl-8 pb-8 md:pb-10">
            <div class="space-y-10">
              <article v-for="(item, index) in timeline" :key="index">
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
        </div>
      </section>

      <!-- 联系方式（移动端最后，桌面端左下） -->
      <section
        class="order-4 rounded-2xl border border-black/[0.08] bg-white/70 p-6 shadow-lg shadow-black/5 backdrop-blur-xl lg:order-none lg:col-start-1 lg:row-start-3 lg:self-start dark:border-white/[0.12] dark:bg-zinc-900/70"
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
  </div>
</template>
