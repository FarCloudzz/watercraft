<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import Dock from '@/components/ui/Dock/Dock.vue'
import DockIcon from '@/components/ui/Dock/DockIcon.vue'

interface NavItem {
  /** 路由名；admin 是特例，直接跳后台路径 */
  name: string
  label: string
  /** Element Plus 图标名（已全局注册） */
  icon: string
  /** 图标底色渐变 */
  gradient: string
}

const items: NavItem[] = [
  { name: 'welcome', label: '首页', icon: 'HomeFilled', gradient: 'from-sky-400 to-blue-600' },
  { name: 'catalog', label: '目录', icon: 'Collection', gradient: 'from-emerald-400 to-teal-600' },
  { name: 'about', label: '关于', icon: 'Avatar', gradient: 'from-amber-400 to-orange-600' },
  { name: 'life', label: '生活', icon: 'Camera', gradient: 'from-rose-400 to-pink-600' },
  { name: 'works', label: '作品', icon: 'Star', gradient: 'from-violet-400 to-purple-600' },
  { name: 'admin', label: '后台', icon: 'Setting', gradient: 'from-zinc-500 to-zinc-700' },
]

const router = useRouter()
const route = useRoute()

function go(item: NavItem) {
  if (item.name === 'admin') {
    router.push('/admin/dashboard')
    return
  }
  router.push({ name: item.name })
}
</script>

<template>
  <Dock
    :magnification="76"
    :distance="120"
    class="border-white/50 bg-white/40 shadow-xl shadow-black/5 backdrop-blur-xl dark:border-white/10 dark:bg-black/40"
  >
    <DockIcon
      v-for="item in items"
      :key="item.name"
      :title="item.label"
      @click="go(item)"
    >
      <span
        class="flex size-full items-center justify-center rounded-full bg-gradient-to-br text-white shadow-inner transition-shadow"
        :class="[item.gradient, route.name === item.name ? 'ring-2 ring-white/90' : '']"
      >
        <el-icon :size="19"><component :is="item.icon" /></el-icon>
      </span>
    </DockIcon>
  </Dock>
</template>
