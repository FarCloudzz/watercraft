<script setup lang="ts">
defineProps<{
  title: string
  /** 计划实现的里程碑，如 M2 / M5 */
  milestone: string
  note?: string
}>()
</script>

<template>
  <div class="rounded-xl border border-dashed border-zinc-300 bg-white p-10 text-center dark:border-zinc-700 dark:bg-zinc-900">
    <p class="text-3xl">🚧</p>
    <h2 class="mt-3 text-base font-semibold">{{ title }}</h2>
    <p class="mt-1 text-sm text-zinc-500">
      这个模块还没实现，计划在 <span class="font-medium text-zinc-700 dark:text-zinc-300">{{ milestone }}</span> 完成。
    </p>
    <p v-if="note" class="mx-auto mt-3 max-w-md text-xs text-zinc-400">{{ note }}</p>
  </div>
</template>
