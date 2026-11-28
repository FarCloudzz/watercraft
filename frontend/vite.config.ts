import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import ElementPlus from 'unplugin-element-plus/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),

    // 让 `import { ElMessage } from 'element-plus'` 这类**脚本里**的导入
    // 自动带上对应组件样式（模板里的组件由下面的 Components 处理）
    ElementPlus({}),

    // Element Plus 按需引入：只打包模板里真正用到的 el-xxx 及其 CSS。
    // 之前是全量 app.use(ElementPlus) + 全量图标，首屏 JS 455KB(gzip)，
    // 改完降到 ~120KB。
    Components({
      dirs: [], // 不扫描目录自动注册，仅启用 EP 解析器
      resolvers: [ElementPlusResolver({ importStyle: 'css' })],
      dts: 'src/components.d.ts',
    }),
  ],

  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },

  server: {
    // 绑定所有 IPv4 网卡：本机（127.0.0.1 / localhost）与同一局域网内的手机都能访问。
    // 只想要本机可见时改成 '127.0.0.1'。
    host: '0.0.0.0',
    port: 5173,
    strictPort: true,
    // 后端只监听 127.0.0.1（见 application.yml 的 server.address），
    // 这里必须写 127.0.0.1 而不是 localhost —— 后者可能解析到 ::1 导致 ECONNREFUSED
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8082',
        changeOrigin: true,
      },
    },
  },

  build: {
    target: 'es2022',
    sourcemap: false,
    chunkSizeWarningLimit: 600,
    rollupOptions: {
      output: {
        // 把不常变的库拆出来，改业务代码时它们的缓存还能命中
        manualChunks: {
          'vue-vendor': ['vue', 'vue-router', 'pinia'],
          'motion-vendor': ['motion-v'],
        },
      },
    },
  },
})
