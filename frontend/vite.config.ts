import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],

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
    chunkSizeWarningLimit: 1200,
  },
})
