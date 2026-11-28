<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Expand, Fold, HomeFilled } from '@element-plus/icons-vue'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { useAuthStore } from '@/stores/auth'
import { useMenuStore } from '@/stores/menu'
import { lastSitePath } from '@/utils/lastSite'
import { clearDynamicRoutes } from '@/router/dynamic'
import EpIcon from '@/components/biz/EpIcon.vue'
import ThemeToggle from '@/components/biz/ThemeToggle.vue'
// Element Plus 的深色变量（html.dark 下重写 --el-* ）。只在后台的 chunk 里加载，
// 不影响前台首屏体积。
import 'element-plus/theme-chalk/dark/css-vars.css'
import type { MenuNode } from '@/types/models'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const menu = useMenuStore()

const collapsed = ref(false)

/** 返回站点：回到进后台之前停留的那一页；没有记录就回首页 */
const backToSite = computed(() => lastSitePath())

/** 一级里既有"目录"也有直接挂根的菜单（如概览），都按统一结构渲染 */
const sections = computed(() => menu.tree)

const pageTitle = computed(() => (route.meta.title as string | undefined) ?? '')

const collapseIcon = computed(() => (collapsed.value ? Expand : Fold))

function isActive(node: MenuNode) {
  return route.path === node.path
}

async function handleLogout() {
  await auth.logout()
  clearDynamicRoutes(router, menu.reset())
  router.replace({ name: 'adminLogin' })
}
</script>

<template>
  <!-- 后台才需要 Element Plus 的中文文案（表格空态、分页等） -->
  <el-config-provider :locale="zhCn">
    <!--
      高度锁死一屏 + overflow-hidden，滚动交给下面的 <main>。
      不能写成 min-h-screen：全局有 `body { overflow: hidden }`（前台需要），
      外壳一旦被内容撑高，超出的部分既不会产生滚动条、也滚不动。
    -->
    <div class="flex h-svh overflow-hidden bg-zinc-50 dark:bg-zinc-950">
      <!-- 侧边栏 -->
      <aside
        class="flex h-full shrink-0 flex-col border-r border-zinc-200 bg-white transition-[width] duration-200 dark:border-zinc-800 dark:bg-zinc-900"
        :class="collapsed ? 'w-16' : 'w-56'"
      >
        <div
          class="flex h-14 items-center justify-between border-b border-zinc-200 px-4 dark:border-zinc-800"
        >
          <span v-if="!collapsed" class="text-base font-semibold tracking-tight">watercraft</span>
          <el-button text circle size="small" @click="collapsed = !collapsed">
            <component :is="collapseIcon" class="size-[15px]" />
          </el-button>
        </div>

        <nav class="flex-1 overflow-y-auto px-2 py-3">
          <template v-for="section in sections" :key="section.id">
            <!-- 目录：显示分组标题 -->
            <div
              v-if="section.children?.length"
              class="mb-1 mt-3 px-2 text-xs font-medium uppercase tracking-wider text-zinc-400 first:mt-0"
            >
              <span v-if="!collapsed">{{ section.name }}</span>
              <span v-else class="block h-px bg-zinc-200 dark:bg-zinc-800" />
            </div>

            <!-- 叶子节点 -->
            <RouterLink
              v-for="item in section.children?.length ? section.children : [section]"
              :key="item.id"
              :to="item.path"
              :title="collapsed ? item.name : undefined"
              class="mb-0.5 flex items-center gap-2 rounded-md px-2 py-2 text-sm transition-colors"
              :class="[
                isActive(item)
                  ? 'bg-zinc-900 text-white dark:bg-zinc-100 dark:text-zinc-900'
                  : 'text-zinc-600 hover:bg-zinc-100 dark:text-zinc-300 dark:hover:bg-zinc-800',
                collapsed ? 'justify-center' : '',
              ]"
            >
              <EpIcon v-if="item.icon" :name="item.icon" :size="16" />
              <span v-if="!collapsed" class="truncate">{{ item.name }}</span>
            </RouterLink>
          </template>
        </nav>

        <!-- 回前台：后台是独立布局，不给入口就只能改地址栏 -->
        <div class="border-t border-zinc-200 p-2 dark:border-zinc-800">
          <RouterLink
            :to="backToSite"
            :title="collapsed ? '返回站点' : undefined"
            class="flex items-center gap-2 rounded-md px-2 py-2 text-sm text-zinc-500 transition-colors hover:bg-zinc-100 hover:text-zinc-900 dark:text-zinc-400 dark:hover:bg-zinc-800 dark:hover:text-zinc-100"
            :class="collapsed ? 'justify-center' : ''"
          >
            <HomeFilled class="size-4 shrink-0" />
            <span v-if="!collapsed">返回站点</span>
          </RouterLink>
        </div>
      </aside>

      <!-- 主区域 -->
      <div class="flex min-h-0 min-w-0 flex-1 flex-col">
        <header
          class="flex h-14 shrink-0 items-center justify-between border-b border-zinc-200 bg-white px-5 dark:border-zinc-800 dark:bg-zinc-900"
        >
          <h1 class="text-sm font-medium">{{ pageTitle }}</h1>

          <div class="flex items-center gap-3">
            <ThemeToggle
              class="flex size-8 items-center justify-center rounded-md text-zinc-500 transition hover:bg-zinc-100 hover:text-zinc-900 dark:text-zinc-400 dark:hover:bg-zinc-800 dark:hover:text-zinc-100"
            />

            <el-dropdown trigger="click" @command="handleLogout">
              <span
                class="flex cursor-pointer items-center gap-2 text-sm text-zinc-600 dark:text-zinc-300"
              >
                <el-avatar :size="26" :src="auth.user?.avatarUrl ?? undefined">
                  {{ auth.displayName.slice(0, 1) }}
                </el-avatar>
                <span class="hidden sm:inline">{{ auth.displayName }}</span>
                <ArrowDown class="size-[13px]" />
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </header>

        <!-- 唯一滚动容器：header 与侧栏在它外面，所以不会跟着滚走 -->
        <main class="min-h-0 flex-1 overflow-y-auto p-5">
          <RouterView />
        </main>
      </div>
    </div>
  </el-config-provider>
</template>
