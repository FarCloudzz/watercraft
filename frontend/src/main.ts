import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import * as ElementPlusIcons from '@element-plus/icons-vue'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import App from './App.vue'
import router from './router'
import { vPerm } from './directives/perm'

// 顺序有讲究：EP 的样式先引入，Tailwind 在后，保证原子类能覆盖组件库默认样式
import 'element-plus/dist/index.css'
import './styles/tailwind.css'
import './styles/base.css'

const app = createApp(App)

// 全局注册 Element Plus 图标，模板里可直接 <el-icon><Search /></el-icon>
for (const [name, component] of Object.entries(ElementPlusIcons)) {
  app.component(name, component)
}

app.directive('perm', vPerm)

// Pinia 必须在 router 之前安装：路由守卫里会用到 store
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })

app.mount('#app')
