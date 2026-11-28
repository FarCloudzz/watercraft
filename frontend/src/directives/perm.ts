import type { Directive } from 'vue'
import { useAuthStore } from '@/stores/auth'

/**
 * 权限指令：没有对应权限码就把元素从 DOM 里移除。
 *
 * ```html
 * <el-button v-perm="'system:menu:create'">新增</el-button>
 * <el-button v-perm="['system:menu:update', 'system:menu:create']">编辑</el-button>
 * ```
 *
 * 注意：这只是"看不见"，真正的拦截在后端 {@code @PreAuthorize}。
 */
export const vPerm: Directive<HTMLElement, string | string[]> = {
  mounted(el, binding) {
    const auth = useAuthStore()
    if (!auth.hasPerm(binding.value)) {
      el.parentNode?.removeChild(el)
    }
  },
}
