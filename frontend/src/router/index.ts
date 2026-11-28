import { createRouter, createWebHistory } from 'vue-router'
import { staticRoutes } from '@/router/routes/static'
import { setupGuard } from '@/router/guard'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: staticRoutes,
  scrollBehavior: () => ({ top: 0 }),
})

setupGuard(router)

export default router
