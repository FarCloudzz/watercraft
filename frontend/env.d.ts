/// <reference types="vite/client" />

export {}

declare module 'vue' {
  /** 让模板里的 v-perm 通过类型检查 */
  interface GlobalDirectives {
    vPerm: typeof import('./src/directives/perm')['vPerm']
  }
}
