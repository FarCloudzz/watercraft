<script setup lang="ts">
import { computed, type Component } from 'vue'
import * as EpIcons from '@element-plus/icons-vue'

/**
 * 按名字渲染 Element Plus 图标。
 *
 * 只在**后台**用：它会 import 整个图标集（300+ 个），
 * 但后台是登录后的异步 chunk，不影响访客首屏。
 * 公共站点请直接 `import { HomeFilled } from '@element-plus/icons-vue'`。
 */
const props = withDefaults(
  defineProps<{
    name?: string | null
    size?: number
  }>(),
  { size: 16 },
)

const icon = computed<Component | undefined>(() => {
  const name = props.name
  if (!name) return undefined
  return (EpIcons as unknown as Record<string, Component>)[name]
})
</script>

<template>
  <component
    :is="icon"
    v-if="icon"
    :style="{ width: `${size}px`, height: `${size}px` }"
  />
</template>
