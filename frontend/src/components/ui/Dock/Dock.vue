<template>
    <div
      ref="dockRef"
      :class="
        cn(
          'supports-backdrop-blur:bg-white/10 supports-backdrop-blur:dark:bg-black/10 mx-auto mt-8 flex h-[58px] w-max rounded-2xl border p-2 backdrop-blur-md transition-all gap-4',
          orientation === 'vertical' && 'flex-col w-[58px] h-max',
          props.class,
          dockClass,
        )
      "
      @mousemove="onMouseMove"
      @mouseleave="reset"
      @click="reset"
      @touchend="reset"
      @pointercancel="reset"
      @touchcancel="reset"
    >
      <slot />
    </div>
  </template>
  
  <script setup lang="ts">
  import { ref, computed, provide, type HTMLAttributes } from "vue";
  import { cn } from "@/utils/cn";
  import type { DataOrientation, Direction } from "./types";
  import {
    MOUSE_X_INJECTION_KEY,
    MOUSE_Y_INJECTION_KEY,
    MAGNIFICATION_INJECTION_KEY,
    DISTANCE_INJECTION_KEY,
    ORIENTATION_INJECTION_KEY,
  } from "./injectionKeys";
  
  interface DockProps {
    class?: HTMLAttributes["class"];
    magnification?: number;
    distance?: number;
    direction?: Direction;
    orientation?: DataOrientation;
  }
  
  const props = withDefaults(defineProps<DockProps>(), {
    magnification: 60,
    distance: 140,
    direction: "middle",
    orientation: "horizontal",
  });
  
  const dockRef = ref<HTMLElement | null>(null);
  const mouseX = ref(Infinity);
  const mouseY = ref(Infinity);
  const magnification = computed(() => props.magnification);
  const distance = computed(() => props.distance);
  
  const dockClass = computed(() => ({
    "items-start": props.direction === "top",
    "items-center": props.direction === "middle",
    "items-end": props.direction === "bottom",
  }));
  
  function onMouseMove(e: MouseEvent) {
    // 必须用 clientX/clientY：DockIcon 里是拿 getBoundingClientRect() 算距离的（视口坐标）。
    // 用 pageX/pageY 的话，页面一滚动两者就对不上，磁吸效果直接失效。
    requestAnimationFrame(() => {
      mouseX.value = e.clientX;
      mouseY.value = e.clientY;
    });
  }

  /**
   * 让所有图标回到原始大小。
   *
   * 触摸屏没有「鼠标移出」这回事：手指点完就抬起来了，但最后一次 mousemove 的坐标
   * 会一直留着，于是图标就卡在放大状态（要等下一次触摸别处才恢复）。
   * 所以在 click / touchend / 各种 cancel 上主动复位。
   */
  function reset() {
    requestAnimationFrame(() => {
      mouseX.value = Infinity;
      mouseY.value = Infinity;
    });
  }
  provide(MOUSE_X_INJECTION_KEY, mouseX);
  provide(MOUSE_Y_INJECTION_KEY, mouseY);
  provide(ORIENTATION_INJECTION_KEY, props.orientation);
  provide(MAGNIFICATION_INJECTION_KEY, magnification);
  provide(DISTANCE_INJECTION_KEY, distance);
  </script>