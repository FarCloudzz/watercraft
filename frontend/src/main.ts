import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { vPerm } from './directives/perm'
import { initTheme } from './composables/useTheme'

import './styles/tailwind.css'
import './styles/base.css'
import './styles/markdown.css'

/**
 * 注意：这里**刻意不注册 Element Plus**。
 *
 * 之前是 `app.use(ElementPlus)` + 全量注册图标 + 全量引入 EP 样式，
 * 结果每个访客（包括只看首页的）都要下载 455KB(gzip) JS 和 57KB 样式，
 * 其中 74% 是后台管理才用到的组件库。
 *
 * 现在改成按需：
 *   - 模板里的 `el-xxx` 由 unplugin-vue-components 自动引入（见 vite.config.ts）
 *   - 脚本里的 `ElMessage` 等由 unplugin-element-plus 补样式
 *   - 公共站点用到的图标改为直接从 @element-plus/icons-vue 单个 import
 */
const app = createApp(App)

// 挂载前先定下主题：index.html 的内联脚本已经设过一次，这里把响应式状态对齐
initTheme()

app.directive('perm', vPerm)

// Pinia 必须在 router 之前安装：路由守卫里会用到 store
app.use(createPinia())
app.use(router)

app.mount('#app')
