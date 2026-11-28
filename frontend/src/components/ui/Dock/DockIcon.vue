<template>
    <div
      ref="iconRef"
      class="flex aspect-square cursor-pointer items-center justify-center rounded-full transition-all duration-200 ease-out"
      :style="{
        width: `${iconWidth}px`,
        height: `${iconWidth}px`,
      }"
      :hovered="{
        marginLeft: margin,
        marginRight: margin,
      }"
    >
      <slot />
    </div>
  </template>
  
  <script setup lang="ts">
  import { ref, inject, computed } from "vue";
  import {
    MOUSE_X_INJECTION_KEY,
    MOUSE_Y_INJECTION_KEY,
    MAGNIFICATION_INJECTION_KEY,
    DISTANCE_INJECTION_KEY,
    ORIENTATION_INJECTION_KEY,
  } from "./injectionKeys";
  
  const iconRef = ref<HTMLDivElement | null>(null);
  
  const mouseX = inject(MOUSE_X_INJECTION_KEY, ref(Infinity));
  const mouseY = inject(MOUSE_Y_INJECTION_KEY, ref(Infinity));
  const distance = inject(DISTANCE_INJECTION_KEY);
  const orientation = inject(ORIENTATION_INJECTION_KEY, "vertical");
  const magnification = inject(MAGNIFICATION_INJECTION_KEY);
  const isVertical = computed(() => orientation === "vertical");

  /**
   * 是否支持 hover（即桌面鼠标/触控板）。
   *
   * 触摸屏上没有「悬停」这概念，磁吸放大会导致两个问题：
   *   1. 点一下图标就卡在放大状态（手指抬起不触发 mouseleave）
   *   2. 放大后的图标在窄屏上撑破 Dock
   * 所以纯触摸设备直接固定成基础尺寸。
   */
  const supportsHover =
    typeof window !== "undefined" && window.matchMedia("(hover: hover)").matches;

  const margin = ref(0);
  
  function calculateDistance(val: number) {
    if (isVertical.value) {
      const bounds = iconRef.value?.getBoundingClientRect() || {
        y: 0,
        height: 0,
      };
      return val - bounds.y - bounds.height / 2;
    }
    const bounds = iconRef.value?.getBoundingClientRect() || { x: 0, width: 0 };
    return val - bounds.x - bounds.width / 2;
  }
  
  const iconWidth = computed(() => {
    // 触摸设备不做磁吸：固定 40px，避免卡在放大态
    if (!supportsHover) return 40;

    const distanceCalc = isVertical.value
      ? calculateDistance(mouseY.value)
      : calculateDistance(mouseX.value);
    if (!distance?.value || !magnification?.value) return 40;
    if (Math.abs(distanceCalc) < distance?.value) {
      return (1 - Math.abs(distanceCalc) / distance?.value) * magnification?.value + 40;
    }
  
    return 40;
  });
  </script>