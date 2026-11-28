# watercraft-web

清水个人站点的前端（Vue 3 + Vite + TypeScript）。

## 开发

```bash
pnpm install
pnpm dev          # http://localhost:5173，/api 已代理到 http://localhost:8082
```

> **关于地址**：`vite.config.ts` 里显式设了 `server.host = '127.0.0.1'`，所以
> `http://127.0.0.1:5173` 和 `http://localhost:5173` 都能打开。
> 不设这个值时 Vite 默认只绑 IPv6 的 `localhost`，用 `127.0.0.1` 会得到「目标计算机积极拒绝」。
> 想让局域网内其他设备访问，把它改成 `'0.0.0.0'`。

后端需先启动（见仓库根 README）。首页会调 `GET /api/health` 验证前后端链路。

## 构建

```bash
pnpm build        # vue-tsc 类型检查 + vite 打包到 dist/
pnpm preview      # 本地预览构建产物
```

## 目录约定

| 目录 | 放什么 |
| --- | --- |
| `src/api/` | 接口封装，按后端模块分文件；`http.ts` 是唯一的 axios 实例 |
| `src/components/ui/` | 纯设计系统组件，**禁止** import api / store |
| `src/components/biz/` | 业务组件，可依赖 store 与 api |
| `src/layouts/` | 站点 / 后台 / 阅读器外壳 |
| `src/views/` | 页面，只做编排，单文件 ≤ 300 行 |
| `src/styles/` | `tailwind.css`（主题变量）+ `base.css`（全局基础样式） |
| `src/types/` | 与后端契约对应的类型定义 |

## 注意

- `package.json` 是 `"type": "module"`，配置文件**不要**写 `module.exports`
- Tailwind 是 v3.4，不是 v4：PostCSS 插件仍是 `tailwindcss: {}`，配置走 `tailwind.config.ts`
- 接口前缀 `/api` 由后端 `context-path` 提供，Vite 代理**不做** rewrite
