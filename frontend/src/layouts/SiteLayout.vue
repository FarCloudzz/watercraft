<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from '@/components/biz/SiteHeader.vue'
import SiteSubHeader from '@/components/biz/SiteSubHeader.vue'

const route = useRoute()

/**
 * 所有页面（含首页）都装进同一张居中的卡片：
 *   - 移动端卡片贴边，平板/桌面才留四周留白与圆角
 *   - 卡片高度锁死一屏，滚动发生在卡片内部的容器里 ——
 *     这样下拉刷新时 header / footer 都不会跟着动
 *   - 首页仍然不显示 header / footer（全屏开场页），但**外观和别的页一致**
 */
const isSplash = computed(() => !!route.meta.hideHeader && !!route.meta.hideFooter)
const showHeader = computed(() => !route.meta.hideHeader)
const showFooter = computed(() => !route.meta.hideFooter)

/**
 * 除文章阅读页（完整正文）外，禁止拖拽链接/图片打开新标签页。
 * 选中复制由 CSS 控制（见外层 select-none 与详情页 select-text）。
 */
function onDragStart(event: DragEvent) {
  if (route.name !== 'blogDetail') event.preventDefault()
}
</script>

<template>
  <div
    class="h-svh select-none bg-zinc-100 dark:bg-zinc-900 sm:pl-4 sm:pr-4 lg:pl-6 lg:pr-6"
    @dragstart="onDragStart"
  >
    <div
      class="mx-auto flex h-full w-full max-w-[1352px] flex-col bg-white sm:rounded-2xl sm:border sm:border-black/10 sm:shadow-xl dark:bg-zinc-950 dark:sm:border-white/10"
    >
      <SiteHeader v-if="showHeader" class="sm:rounded-t-2xl" />
      <SiteSubHeader v-if="showHeader" />

      <!--
        唯一的滚动容器：header 与 footer 在它外面，所以不会被下拉刷新带走。
        开场页没有 header，这里改成 overflow-hidden + 圆角，把极光背景裁进卡片的圆角里。
      -->
      <div
        class="flex min-h-0 flex-1 flex-col bg-zinc-50 dark:bg-zinc-950"
        :class="isSplash ? 'overflow-hidden sm:rounded-2xl' : 'overflow-y-auto overscroll-contain'"
      >
        <RouterView />
      </div>

      <footer
        v-if="showFooter"
        class="shrink-0 border-t border-black/5 bg-white px-4 py-2.5 text-center text-xs text-zinc-500 dark:border-white/10 dark:bg-zinc-950 dark:text-zinc-400 sm:rounded-b-2xl"
      >
        © 2026 清水 · watercraft
      </footer>
    </div>
  </div>
</template>
