<script setup lang="ts">
import { computed } from 'vue'
import { Monitor, Moon, Sunny } from '@element-plus/icons-vue'
import { THEME_LABELS, useTheme } from '@/composables/useTheme'

/**
 * 主题切换按钮：点一下在「浅色 → 深色 → 跟随系统」之间循环。
 *
 * 样式由外面传（Dock 里是彩色方块，后台头部是普通图标按钮），
 * 组件本身只负责图标和状态。
 */
const { mode, cycleTheme } = useTheme()

const icon = computed(() => {
  if (mode.value === 'light') return Sunny
  if (mode.value === 'dark') return Moon
  return Monitor
})

const label = computed(() => `主题：${THEME_LABELS[mode.value]}（点击切换）`)
</script>

<template>
  <button type="button" :title="label" :aria-label="label" @click="cycleTheme()">
    <component :is="icon" class="size-[18px]" />
  </button>
</template>
