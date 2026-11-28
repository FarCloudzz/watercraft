import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { doLogin, doLogout, getMe, type LoginPayload } from '@/api/auth'
import type { AuthUser } from '@/types/models'

/**
 * 登录态与权限。
 *
 * 注意：token 存在 HttpOnly Cookie 里，前端**读不到也不需要读**。
 * 判断"是否登录"的唯一依据是 {@link user} 是否为空 —— 启动时用 /auth/me 探一次。
 */
export const useAuthStore = defineStore('auth', () => {
  const user = ref<AuthUser | null>(null)
  /** 是否已经向 /auth/me 探过一次（避免每次导航都请求） */
  const initialized = ref(false)

  const isLoggedIn = computed(() => user.value !== null)

  const roles = computed(() => new Set(user.value?.roles ?? []))
  const permissions = computed(() => new Set(user.value?.permissions ?? []))
  /** admin 角色视为拥有全部权限 */
  const isAdmin = computed(() => roles.value.has('admin'))

  const displayName = computed(() => user.value?.nickname || user.value?.username || '')

  /** 是否拥有权限码；传数组时"任一命中"即通过 */
  function hasPerm(perm?: string | string[] | null): boolean {
    if (!perm) return true
    if (isAdmin.value) return true
    const list = Array.isArray(perm) ? perm : [perm]
    return list.some((item) => permissions.value.has(item))
  }

  /** 启动时探一次登录态；401 视为未登录，不抛错 */
  async function init() {
    if (initialized.value) return
    try {
      user.value = await getMe()
    } catch {
      user.value = null
    } finally {
      initialized.value = true
    }
  }

  async function login(payload: LoginPayload) {
    const result = await doLogin(payload)
    user.value = {
      userId: result.userId,
      username: result.username,
      nickname: result.nickname,
      avatarUrl: result.avatarUrl,
      roles: result.roles,
      permissions: result.permissions,
    }
    initialized.value = true
    return result
  }

  async function logout() {
    try {
      await doLogout()
    } catch {
      // 后端不可用时也要能退出前端
    } finally {
      user.value = null
      initialized.value = true
    }
  }

  return {
    user,
    initialized,
    isLoggedIn,
    isAdmin,
    roles,
    permissions,
    displayName,
    hasPerm,
    init,
    login,
    logout,
  }
})
