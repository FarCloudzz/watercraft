/**
 * 记住「最后一次停留的站点页面」。
 *
 * 后台的「返回站点」要回到进后台之前那一页，而不是永远回首页。
 * 存在 sessionStorage：只对本次会话有意义，关掉标签页就重置。
 */
const KEY = 'watercraft:lastSitePath'

/** 后台与错误页没有"回去的意义" */
function isSitePath(path: string) {
  if (!path.startsWith('/')) return false
  if (path === '/admin' || path.startsWith('/admin/')) return false
  if (path === '/403' || path === '/404') return false
  return true
}

export function rememberSitePath(path: string) {
  try {
    if (!isSitePath(path)) return
    sessionStorage.setItem(KEY, path)
  } catch {
    // 隐私模式下 sessionStorage 可能不可用，忽略即可
  }
}

/** 取上次停留的站点页面，没有就回首页 */
export function lastSitePath(): string {
  try {
    const saved = sessionStorage.getItem(KEY)
    return saved && isSitePath(saved) ? saved : '/'
  } catch {
    return '/'
  }
}
