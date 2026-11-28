<script setup lang="ts">
import { Motion } from 'motion-v'
import { useRouter } from 'vue-router'
import AuroraBackground from '@/components/ui/AuroraBackground/AuroraBackground.vue'
import CardContainer from '@/components/ui/Card3D/CardContainer.vue'
import CardBody from '@/components/ui/Card3D/CardBody.vue'
import CardItem from '@/components/ui/Card3D/CardItem.vue'
import { responsiveImage, type ResponsiveImage } from '@/utils/image'

interface CatalogEntry {
  title: string
  subtitle: string
  image: ResponsiveImage
  action: string
  /** 路由名，或 'admin' 表示后台 */
  target: string
}

const entries: CatalogEntry[] = [
  {
    title: '作者简介',
    subtitle: "Water's Introduction",
    image: responsiveImage('self2'),
    action: '进入',
    target: 'about',
  },
  {
    title: 'Caritas Wiki',
    subtitle: 'A Wiki',
    image: responsiveImage('wiki1'),
    action: '开始',
    target: 'wiki',
  },
  {
    title: '个人作品展',
    subtitle: "Water's Work",
    image: responsiveImage('data2'),
    action: '查看',
    target: 'works',
  },
  {
    title: '生活记录',
    subtitle: "Water's Life",
    image: responsiveImage('dog'),
    action: '看看',
    target: 'life',
  },
  {
    title: '文章阅读',
    subtitle: 'Some Articles',
    image: responsiveImage('art2'),
    action: '阅读',
    target: 'blog',
  },
  {
    title: '站点管理',
    subtitle: 'To Manage',
    image: responsiveImage('data1'),
    action: '前往',
    target: 'admin',
  },
]

const router = useRouter()

function go(target: string) {
  if (target === 'admin') {
    router.push('/admin/dashboard')
    return
  }
  router.push({ name: target })
}
</script>

<template>
  <AuroraBackground>
    <Motion
      as="div"
      :initial="{ opacity: 0, y: 40, filter: 'blur(10px)' }"
      :while-in-view="{ opacity: 1, y: 0, filter: 'blur(0px)' }"
      :transition="{ delay: 0.2, duration: 0.8, ease: 'easeInOut' }"
      class="relative z-10 flex flex-wrap justify-center gap-10 px-4 pb-24 pt-32"
    >
      <CardContainer
        v-for="(entry, index) in entries"
        :key="entry.title"
        container-class="w-full max-w-[25rem]"
        class="w-full"
      >
        <CardBody
          class="group/card relative h-auto w-full rounded-xl border border-black/[0.1] bg-gray-50 p-6 dark:border-white/[0.2] dark:bg-black dark:hover:shadow-2xl dark:hover:shadow-emerald-500/[0.1]"
        >
          <CardItem
            :translate-z="50"
            class="mx-auto text-xl font-bold text-neutral-600 dark:text-white"
          >
            {{ entry.title }}
          </CardItem>

          <CardItem
            as="p"
            :translate-z="60"
            class="mx-auto mt-2 max-w-sm text-sm text-neutral-500 dark:text-neutral-300"
          >
            {{ entry.subtitle }}
          </CardItem>

          <CardItem :translate-z="100" class="relative mt-4 w-full">
            <img
              :src="entry.image.src"
              :srcset="entry.image.srcset"
              sizes="(min-width: 1024px) 384px, (min-width: 640px) 45vw, 88vw"
              :alt="entry.title"
              :loading="index === 0 ? 'eager' : 'lazy'"
              :fetchpriority="index === 0 ? 'high' : 'auto'"
              decoding="async"
              class="aspect-video w-full rounded-xl object-cover group-hover/card:shadow-xl"
            />
          </CardItem>

          <div class="mt-4 flex justify-center">
            <CardItem
              :translate-z="20"
              as="button"
              class="rounded-xl bg-black px-4 py-2 text-xs font-bold text-white dark:bg-white dark:text-black"
              @click="go(entry.target)"
            >
              {{ entry.action }}
            </CardItem>
          </div>
        </CardBody>
      </CardContainer>
    </Motion>
  </AuroraBackground>
</template>
