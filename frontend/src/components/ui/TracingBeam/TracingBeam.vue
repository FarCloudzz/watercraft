<template>
  <div
    ref="tracingBeamRef"
    :class="cn('relative w-full max-w-4xl mx-auto h-full', $props.class)"
  >
    <!--
      线的水平位置：容器内 0~20px。
      桌面端原本是 -left-12(48px)，但使用处的卡片只有 p-8(32px) 内边距，
      线会被推到卡片左边框上；统一成净 0（-left-4 配 svg 的 ml-4），线完全落在容器内。
    -->
    <div class="absolute -left-4 top-0">
      <!-- 端点：压在线的起点上，线从圆的中心往下画 -->
      <div
        class="absolute top-0 left-[27px] z-10 flex size-4 items-center justify-center rounded-full border border-neutral-200 bg-white shadow-sm dark:border-neutral-700 dark:bg-zinc-900"
      >
        <span class="size-2 rounded-full bg-emerald-500" />
      </div>

      <svg
        :viewBox="`0 0 20 ${svgHeight}`"
        width="20"
        :height="svgHeight"
        class="ml-4 block"
        aria-hidden="true"
      >
        <!-- 底轨：整条线始终可见，颜色很淡 -->
        <path
          ref="trackRef"
          :d="beamPath"
          fill="none"
          stroke="#9091A0"
          stroke-opacity="0.26"
        />

        <!--
          已填充的部分：靠 stroke-dashoffset 从顶部往下长。
          这里不用"移动的色带"——那样一进页面就有 45% 是亮的，看起来像已经填满了。
        -->
        <path
          :d="beamPath"
          fill="none"
          stroke="url(#beam-gradient)"
          stroke-width="1.5"
          stroke-linecap="round"
          :stroke-dasharray="pathLength"
          :stroke-dashoffset="spring.offset"
          class="motion-reduce:hidden"
        />

        <defs>
          <linearGradient
            id="beam-gradient"
            gradientUnits="userSpaceOnUse"
            x1="0"
            x2="0"
            y1="0"
            :y2="svgHeight"
          >
            <stop offset="0" stop-color="#18CCFC" />
            <stop offset="0.45" stop-color="#6344F5" />
            <stop offset="1" stop-color="#AE48FF" />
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
  import { cn } from "@/utils/cn";
  import { useSpring } from "vue-use-spring";
  import { ref, computed, onMounted, onUnmounted, watch } from "vue";

  defineProps({
    class: String,
  });

  const tracingBeamRef = ref<HTMLDivElement>();
  const tracingBeamContentRef = ref<HTMLDivElement>();
  const trackRef = ref<SVGPathElement>();

  const svgHeight = ref(0);
  const pathLength = ref(0);
  /** 0~1：这条线被"填"了多少 */
  const progress = ref(0);

  /** 线的路径：从端点下方开始，中间一个折角，最后落在内容底部 */
  const beamPath = computed(
    () => `M 19 16 V ${svgHeight.value * 0.8} l -18 24 V ${svgHeight.value}`,
  );

  /**
   * 真正的滚动容器。
   *
   * 站点整体是「body 不滚、内部容器滚」的布局，所以不能直接监听 window。
   * 这里往上找最近的可滚动祖先：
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
      if (
        (overflowY === "auto" || overflowY === "scroll") &&
        node.scrollHeight > node.clientHeight + 1
      ) {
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

  /** dashoffset：整条路径长度减去已经填的部分 */
  const dashOffset = computed(() => pathLength.value * (1 - progress.value));

  const spring = useSpring({ offset: 0 }, { tension: 90, friction: 26, precision: 0.5 });

  watch(dashOffset, (value) => {
    spring.offset = value;
  });

  function updateScrollYProgress() {
    if (!tracingBeamRef.value) return;

    const beamRect = tracingBeamRef.value.getBoundingClientRect();
    const viewport = viewportRect();

    // 相对滚动容器可视区的位置：0 = 正好贴住容器顶部，负数 = 已被滚上去
    const relativeTop = beamRect.top - viewport.top;

    // 行程要用**内容高度**算：组件根节点带 h-full，在固定高度的滚动容器里
    // 会被压成视口高，用它算出来的行程是 0。
    const contentHeight = svgHeight.value || beamRect.height;

    // 两种场景要用两种归一化，不能混：
    //  PC：滚动容器装的就是这条线（容器内容 ≈ 线），进度 = 线被滚过去多少 / 可滚距离。
    //      用「进入视口」的算法会让初始进度不是 0。
    //  移动端：线嵌在长页面里，进度应该等于「线露出来了多少」，到页面底部正好填满。
    const scrollRange = scrollParent.value
      ? scrollParent.value.scrollHeight - scrollParent.value.clientHeight
      : Number.POSITIVE_INFINITY;
    const beamIsTheContent = scrollRange <= contentHeight + 80;

    let ratio: number;
    if (beamIsTheContent) {
      const travel = contentHeight - viewport.height;
      const scrolled = relativeTop <= 0 ? -relativeTop : 0;
      ratio = travel > 1 ? scrolled / travel : 0;
    } else {
      const viewportBottom = viewport.top + viewport.height;
      const beamTop = beamRect.top;
      ratio = (viewportBottom - beamTop) / contentHeight;
    }

    progress.value = Math.min(Math.max(ratio, 0), 1);
  }

  /** 路径长度要拿到实际几何后才准 */
  function measurePath() {
    if (!trackRef.value) return;
    try {
      pathLength.value = trackRef.value.getTotalLength();
    } catch {
      pathLength.value = 0;
    }
    // 高度为 0 时 path 退化，长度会量成 0，按直线估个兜底值
    if (!pathLength.value || pathLength.value < 1) {
      pathLength.value = svgHeight.value * 1.05;
    }
  }

  function updateSVGHeight() {
    if (!tracingBeamContentRef.value) return;
    svgHeight.value = tracingBeamContentRef.value.offsetHeight;
  }

  // 高度变化后要重算。必须等 DOM 打完补丁（flush: 'post'）再量长度：
  // 否则量到的是上一条 path（高度还 0），getTotalLength() 会返回 0，线根本画不出来。
  let firstMeasure = true;
  watch(
    svgHeight,
    () => {
      measurePath();
      updateScrollYProgress();
      if (firstMeasure) {
        // 首次量到真实长度时直接摆到当前进度，不播动画
        spring.offset = dashOffset.value;
        firstMeasure = false;
      }
    },
    { flush: 'post' },
  );

  let resizeObserver: ResizeObserver | null = null;
  let scrollTarget: HTMLElement | Window = window;

  onMounted(() => {
    scrollParent.value = findScrollParent(tracingBeamRef.value ?? null);
    scrollTarget = scrollParent.value ?? window;

    scrollTarget.addEventListener("scroll", updateScrollYProgress as EventListener, {
      passive: true,
    });
    window.addEventListener("resize", updateScrollYProgress);

    updateSVGHeight();
    measurePath();
    updateScrollYProgress();
    // 初始不播动画：直接把 offset 摆到当前进度
    spring.offset = dashOffset.value;

    resizeObserver = new ResizeObserver(() => updateSVGHeight());
    if (tracingBeamContentRef.value) {
      resizeObserver.observe(tracingBeamContentRef.value);
    }
  });

  onUnmounted(() => {
    scrollTarget.removeEventListener("scroll", updateScrollYProgress as EventListener);
    window.removeEventListener("resize", updateScrollYProgress);
    resizeObserver?.disconnect();
  });
</script>
