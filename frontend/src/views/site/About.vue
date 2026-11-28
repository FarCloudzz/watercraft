<script setup lang="ts">
import { Motion } from 'motion-v'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import ExpandableGallery from '@/components/ui/ExpandableGallery/ExpandableGallery.vue'
import TracingBeam from '@/components/ui/TracingBeam/TracingBeam.vue'
import FormContainer from '@/components/ui/FormContainer/index.vue'
import TextViewer from '@/components/ui/textViewer/textViewer.vue'

const images = ['/images/me1.jpg', '/images/me2.jpg', '/images/me3.jpg']

const sections = [
  {
    title: 'INTRODUCTION',
    body: `归根结底，这个世界是专为你而造的。
你存在，世界就活着。
你幸福，世界就亮了。
你沮丧，世界就陷入灰暗。
你仁慈，世界就对一切都宽容。
你恨，世界就恶毒。
你放弃，世界就毁灭了。
世界上最重要的人就是你。
请不要放弃。`,
  },
  {
    title: 'ABOUT',
    body: `Know things, went places, done deeds, won fights, and still cute.`,
  },
  {
    title: 'SKILLS',
    body: `C/C++、Python、Java、C#、SQL
HTML/CSS、JavaScript、TypeScript、Vue
Unity3D、Blender、Git、DigitalTwin`,
  },
]

const timeline = [
  {
    badge: '2016.9 - 2020.6',
    title: '华中农业大学 · 水族科学与技术',
    description: ['水生生物学、动物学、水产养殖学'],
  },
  {
    badge: '2020.9 - 2023.6',
    title: '中国科学技术大学 · 软件工程硕士',
    description: ['操作系统、计算机网络、编译原理、数据库系统、人工智能'],
  },
  {
    badge: '2021.7 - 2021.10',
    title: 'Huawei · SW Intern',
    description: ['LTE 协议栈、Python、C++'],
  },
  {
    badge: '2021.11 - 2022.7',
    title: 'Intel · FWOS Intern',
    description: ['RTOS、Zephyr、驱动开发、C、Jira'],
  },
  {
    badge: '2023.7 - 至今',
    title: 'BYD · 高级软件工程师',
    description: ['SQLServer、C#/.NET、Java、Python、Unity3D、MES、PLC'],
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
      class="relative z-10 mx-auto w-full max-w-6xl px-4 pb-24 pt-28"
    >
      <div
        class="overflow-hidden rounded-2xl bg-white/70 shadow-2xl shadow-black/10 backdrop-blur-xl dark:bg-zinc-900/70"
      >
        <div class="grid gap-0 lg:grid-cols-[minmax(0,9fr)_minmax(0,11fr)]">
          <!-- 左：图集 -->
          <div class="p-6 lg:p-10">
            <ExpandableGallery
              :images="images"
              class="h-[26rem] w-full rounded-xl shadow-lg lg:h-[32rem]"
            />
          </div>

          <!-- 右：文字 + 时间线 + 联系 -->
          <div class="max-h-[80vh] overflow-y-auto p-6 lg:p-10">
            <TextViewer
              v-for="(section, index) in sections"
              :key="section.title"
              :title="section.title"
              :index="index"
              :body="section.body"
            />

            <section class="mt-10">
              <h2 class="mb-6 text-sm font-semibold tracking-[0.2em] text-zinc-400">
                PROFESSIONAL TIMELINE
              </h2>

              <TracingBeam class="pl-4">
                <div class="space-y-8">
                  <article v-for="item in timeline" :key="item.title">
                    <div
                      class="mb-2 w-fit rounded-full bg-black px-2.5 py-0.5 text-xs text-white dark:bg-white dark:text-black"
                    >
                      {{ item.badge }}
                    </div>
                    <p class="mb-1.5 text-lg font-medium">{{ item.title }}</p>
                    <p
                      v-for="(line, idx) in item.description"
                      :key="idx"
                      class="text-sm leading-relaxed text-zinc-500 dark:text-zinc-400"
                    >
                      {{ line }}
                    </p>
                  </article>
                </div>
              </TracingBeam>
            </section>

            <FormContainer class="mx-auto mt-12" />
          </div>
        </div>
      </div>
    </Motion>
  </AuroraBackground>
</template>
