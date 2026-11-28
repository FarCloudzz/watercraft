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
    // 显式绑 IPv4：默认只监听 IPv6 的 localhost，导致 http://127.0.0.1:5173 被拒
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,
    // 后端 context-path 就是 /api，所以这里只做转发，不做 rewrite
    proxy: {
      '/api': {
        target: 'http://localhost:8082',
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
