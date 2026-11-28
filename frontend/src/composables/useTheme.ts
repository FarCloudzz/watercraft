import { computed, ref } from 'vue'

/**
 * 主题（亮色 / 深色 / 跟随系统）。
 *
 * 设计要点：
 *   1. 用**模块级单例**而不是 Pinia —— 主题只在一个很小的范围里用（两个按钮），
 *      而且要在 app 挂载之前就能读到（避免闪白）。
 *   2. 真相只有一个：`<html class="dark">`。Tailwind 配的是 `darkMode: 'selector'`，
 *      所有 `dark:` 变体都挂在这个类上。
 *   3. 同时设置 `color-scheme`，让原生滚动条、输入框、自动填充也跟着变，
 *      否则深色页面里会出现一条亮色滚动条。
 */
export type ThemeMode = 'light' | 'dark' | 'system'

export const THEME_STORAGE_KEY = 'watercraft-theme'

/** 循环切换的顺序 */
const MODES: ThemeMode[] = ['light', 'dark', 'system']

export const THEME_LABELS: Record<ThemeMode, string> = {
  light: '浅色',
  dark: '深色',
  system: '跟随系统',
}

function systemPrefersDark(): boolean {
  return typeof window !== 'undefined' && window.matchMedia('(prefers-color-scheme: dark)').matches
}

function readStoredMode(): ThemeMode {
  try {
    const raw = localStorage.getItem(THEME_STORAGE_KEY)
    if (raw === 'light' || raw === 'dark' || raw === 'system') return raw
  } catch {
    // 隐私模式下 localStorage 可能抛错，忽略即可
  }
  // 首次访问跟随系统
  return 'system'
}

const mode = ref<ThemeMode>(readStoredMode())
const systemDark = ref(systemPrefersDark())

/** 当前实际是不是深色（system 模式下取决于系统） */
export const isDark = computed(
  () => mode.value === 'dark' || (mode.value === 'system' && systemDark.value),
)

function apply() {
  if (typeof document === 'undefined') return
  const root = document.documentElement
  root.classList.toggle('dark', isDark.value)
  root.style.colorScheme = isDark.value ? 'dark' : 'light'
  // iOS 状态栏、Android 地址栏的颜色也跟着走，否则深色页面顶上会挂一条白条
  document
    .querySelector('meta[name="theme-color"]')
    ?.setAttribute('content', isDark.value ? '#09090b' : '#fafafa')
}

export function setThemeMode(next: ThemeMode) {
  mode.value = next
  try {
    localStorage.setItem(THEME_STORAGE_KEY, next)
  } catch {
    // 存不了就算了，本次会话仍然生效
  }
  apply()
}

/** 亮 → 深 → 跟随系统 → 亮 */
export function cycleTheme() {
  const index = MODES.indexOf(mode.value)
  setThemeMode(MODES[(index + 1) % MODES.length])
}

let initialized = false

/**
 * 在 `app.mount()` 之前调用一次。
 *
 * index.html 里还有一段内联脚本做同样的事 —— 那段是为了在 CSS 加载前就定下主题，
 * 避免深色用户看到一帧白屏。这里负责把 ref 的状态和 DOM 对齐，并开始监听系统变化。
 */
export function initTheme() {
  if (initialized || typeof window === 'undefined') return
  initialized = true

  systemDark.value = systemPrefersDark()
  apply()

  window
    .matchMedia('(prefers-color-scheme: dark)')
    .addEventListener('change', (event) => {
      systemDark.value = event.matches
      // 只有 system 模式才需要响应系统变化
      if (mode.value === 'system') apply()
    })
}

export function useTheme() {
  return { mode, isDark, setThemeMode, cycleTheme }
}
