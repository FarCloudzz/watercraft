<template>
  <div
    ref="tracingBeamRef"
    :class="cn('relative w-full max-w-4xl mx-auto h-full', $props.class)"
  >
    <!--
      线的水平位置：容器内 0~20px。
      桌面端原本是 -left-12(48px)，但使用处的卡片只有 p-8(32px) 内边距，
      线会被推到卡片左边框上；改成 -left-8(32px)，线落在卡片内部 ~17px 处。
    -->
    <div class="absolute -left-4 top-3 md:-left-8">
      <div
        :style="{
          boxShadow: scrollYProgress > 0 ? 'none' : 'rgba(0, 0, 0, 0.24) 0px 3px 8px',
        }"
        class="border-netural-200 ml-[27px] flex size-4 items-center justify-center rounded-full border shadow-sm"
      >
        <Motion
          :animate="{
            backgroundColor: scrollYProgress > 0 ? 'white' : 'var(--emerald-500)',
            borderColor: scrollYProgress > 0 ? 'white' : 'var(--emerald-600)',
          }"
          class="size-2 rounded-full border border-neutral-300 bg-white"
        />
      </div>
      <svg
        :viewBox="`0 0 20 ${svgHeight}`"
        width="20"
        :height="svgHeight"
        class="ml-4 block"
        aria-hidden="true"
      >
        <path
          :d="`M 1 0V -36 l 18 24 V ${svgHeight * 0.8} l -18 24V ${svgHeight}`"
          fill="none"
          stroke="#9091A0"
          stroke-opacity="0.16"
        ></path>
        <path
          :d="`M 1 0V -36 l 18 24 V ${svgHeight * 0.8} l -18 24V ${svgHeight}`"
          fill="none"
          stroke="url(#gradient)"
          stroke-width="1.25"
          class="motion-reduce:hidden"
        ></path>
        <defs>
          <linearGradient
            id="gradient"
            gradientUnits="userSpaceOnUse"
            x1="0"
            x2="0"
            :y1="spring.y1"
            :y2="spring.y2"
          >
            <stop
              stop-color="#18CCFC"
              stop-opacity="0"
            ></stop>
            <stop stop-color="#18CCFC"></stop>
            <stop
              offset="0.325"
              stop-color="#6344F5"
            ></stop>
            <stop
              offset="1"
              stop-color="#AE48FF"
              stop-opacity="0"
            ></stop>
          </linearGradient>
        </defs>
      </svg>
    </div>
    <div ref="tracingBeamContentRef">
      <slot />
    </div>
  </div>
</template>

<script lang="ts" setup>
  import { Motion } from "motion-v";
  import { cn } from "@/utils/cn";
  import { useSpring } from "vue-use-spring";
  import { ref, computed, onMounted, onUnmounted, watch } from "vue";

  defineProps({
    class: String,
  });

  const tracingBeamRef = ref<HTMLDivElement>();
  const tracingBeamContentRef = ref<HTMLDivElement>();

  const scrollYProgress = ref(0);
  const svgHeight = ref(0);
  const scrollPercentage = ref(0);

  /**
   * 真正的滚动容器。
   *
   * 站点整体是「body 不滚、内部容器滚」的布局，所以不能直接监听 window ——
   * 那样这条渐变线只会停在初始位置。这里往上找最近的可滚动祖先：
   *   - 关于页 PC：时间线自己那个 overflow-y-auto 容器
   *   - 关于页移动端：SiteLayout 的内容容器
   * 找不到才退回 window。
   */
  const scrollParent = ref<HTMLElement | null>(null);

  function findScrollParent(start: HTMLElement | null): HTMLElement | null {
    let node = start?.parentElement ?? null;
    while (node && node !== document.body) {
      const style = getComputedStyle(node);
      const overflowY = style.overflowY;
      if ((overflowY === "auto" || overflowY === "scroll") && node.scrollHeight > node.clientHeight + 1) {
        return node;
      }
      node = node.parentElement;
    }
    return null;
  }

  /** 视口 = 滚动容器的可视区；退回 window 时就是浏览器视口 */
  function viewportRect(): { top: number; height: number } {
    const parent = scrollParent.value;
    if (parent) {
      return { top: parent.getBoundingClientRect().top, height: parent.clientHeight };
    }
    return { top: 0, height: window.innerHeight };
  }

  const computedY1 = computed(
    () =>
      mapRange(scrollYProgress.value, 0, 0.8, scrollYProgress.value, svgHeight.value) *
      (1.4 - scrollPercentage.value),
  );

  const computedY2 = computed(
    () =>
      mapRange(scrollYProgress.value, 0, 1, scrollYProgress.value, svgHeight.value - 500) *
      (1.4 - scrollPercentage.value),
  );

  const spring = useSpring(
    { y1: computedY1.value, y2: computedY2.value },
    { tension: 80, friction: 26, precision: 0.01 },
  );

  watch(computedY1, (newY1) => {
    spring.y1 = newY1;
  });

  watch(computedY2, (newY2) => {
    spring.y2 = newY2;
  });

  function updateScrollYProgress() {
    if (!tracingBeamRef.value) return;

    const beamRect = tracingBeamRef.value.getBoundingClientRect();
    const viewport = viewportRect();
    const elementHeight = beamRect.height;

    // 相对滚动容器可视区的位置：0 = 正好贴住容器顶部
    const relativeTop = beamRect.top - viewport.top;

    scrollPercentage.value = (viewport.height - relativeTop) / (viewport.height + elementHeight);
    scrollYProgress.value = (relativeTop / viewport.height) * -1;
  }

  let resizeObserver: ResizeObserver | null = null;
  /** 实际挂监听的滚动目标（在 onMounted 里确定，卸载时按它清理） */
  let scrollTarget: HTMLElement | Window = window;

  onMounted(() => {
    scrollParent.value = findScrollParent(tracingBeamRef.value ?? null);
    scrollTarget = scrollParent.value ?? window;

    scrollTarget.addEventListener("scroll", updateScrollYProgress as EventListener, { passive: true });
    window.addEventListener("resize", updateScrollYProgress);

    updateScrollYProgress();

    resizeObserver = new ResizeObserver(() => updateSVGHeight());
    if (tracingBeamContentRef.value) {
      resizeObserver.observe(tracingBeamContentRef.value);
    }
    updateSVGHeight();
  });

  onUnmounted(() => {
    scrollTarget.removeEventListener("scroll", updateScrollYProgress as EventListener);
    window.removeEventListener("resize", updateScrollYProgress);
    resizeObserver?.disconnect();
  });

  function updateSVGHeight() {
    if (!tracingBeamContentRef.value) return;
    svgHeight.value = tracingBeamContentRef.value.offsetHeight;
  }

  function mapRange(
    value: number,
    inMin: number,
    inMax: number,
    outMin: number,
    outMax: number,
  ): number {
    return ((value - inMin) * (outMax - outMin)) / (inMax - inMin) + outMin;
  }
</script>
