# watercraft

> 清水（Water）的个人站点 —— **博客 · 知识库 · 作品集 · 后台管理**

`watercraft` 由旧的 [`mySystem_PC/waterWiki`](../mySystem_PC/waterWiki) 重构而来：

- **视觉语言 100% 保留** —— Aurora 渐变背景、macOS 磁吸 Dock、3D 倾斜卡片、Canvas 粒子图、Babylon 模型、Markdown 编辑器、Inspira UI 风格组件。
- **工程结构整体重写** —— 单文件巨石页拆分，组件分为「设计系统 / 业务 / 布局 / 页面」四层；接口层、路由层、状态层全部重做。
- **补齐后端** —— JDK 21 + Spring Boot 3.5 + PostgreSQL 19，含 RBAC 后台与内容管理。

原项目保留在 `../mySystem_PC/waterWiki` 作为只读参考实现，不再演进。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 前端 | Vue 3.5 · Vite 6 · TypeScript 5.8 · Pinia · vue-router 4 |
| UI | Element Plus 2.11 · Tailwind CSS 3.4 · motion-v · 自研 Inspira 组件 |
| 后端 | JDK 21 · Spring Boot 3.5 · Spring Security · MyBatis-Plus · Flyway |
| 数据库 | PostgreSQL 19 |
| 构建 | Maven 多模块 · pnpm |
| 端口 | 后端 `8082`（`/api`）· 前端 dev `5173` |

## 目录结构（目标态）

```
watercraft/
├── docs/                        规划与设计文档
├── backend/                     Java 后端（Maven 多模块）
│   ├── pom.xml                  聚合 POM
│   ├── watercraft-common/       通用层：Result / 异常 / 分页 / 工具 / 枚举 / DTO
│   ├── watercraft-dao/          持久层：DO / Mapper / XML / Flyway 迁移脚本
│   ├── watercraft-service/      业务层：接口 + 实现 + 事务
│   └── watercraft-api/          Web 层：启动类 / Controller / Security / 配置
└── frontend/                    Vue 3 前端（Vite）
    ├── public/                  静态资源（图标、3D 模型）
    └── src/
        ├── api/                 接口封装，按后端模块分组
        ├── assets/              样式与图片
        ├── components/          ui/（设计系统） + biz/（业务组件）
        ├── composables/         组合式函数
        ├── layouts/             站点 / 后台 / 阅读器三种外壳
        ├── router/              路由表与守卫
        ├── stores/              Pinia
        ├── styles/              Tailwind 入口与 Markdown 排版
        ├── types/               类型定义
        ├── utils/               cache / format / perm
        └── views/               site / blog / wiki / admin
```

模块间依赖严格单向：`api → service → dao → common`。

## 文档索引

| 文档 | 说明 |
| --- | --- |
| [01 · 架构与技术选型](docs/01-架构与技术选型.md) | 模块划分、依赖方向、关键决策记录（ADR）、与旧项目的取舍 |
| [02 · 数据库设计](docs/02-数据库设计.md) | 命名约定、表结构、索引与全文检索、迁移规范 |
| [03 · 接口契约](docs/03-接口契约.md) | 统一响应、认证流程、REST 约定、旧接口映射表 |
| [04 · 前端重构方案](docs/04-前端重构方案.md) | 目录重构、组件分层红线、必修缺陷清单、请求层设计 |
| [05 · 开发路线图](docs/05-开发路线图.md) | 里程碑与验收标准、环境准备、风险清单 |

## 进度

- [x] **M0-1** 仓库初始化、目录规划、设计文档
- [ ] **M0-2** 后端骨架：聚合 POM、四个模块、启动类、Flyway V1、`/api/health`
- [ ] **M0-3** 前端骨架：Vite + TS + Tailwind + Element Plus，能显示一个占位页
- [ ] **M1** 认证 + RBAC + 动态菜单 + 列元数据
- [ ] **M2** 内容域后端（博客 / Wiki / 站点内容）
- [ ] **M3** 站点前台迁移
- [ ] **M4** 博客与 Wiki 阅读 / 编辑
- [ ] **M5** 后台完善
- [ ] **M6** 上线打磨

## 快速开始

M0-2 / M0-3 完成后补充完整命令。当前仓库只有文档与目录骨架：

```bash
# 后端（M0-2 之后可用）
cd backend && mvn -pl watercraft-api -am spring-boot:run

# 前端（M0-3 之后可用）
cd frontend && pnpm install && pnpm dev
```

## 约定

- 分支：`main` 受保护；功能分支 `feat/m1-auth`、`fix/menu-tree`
- 提交：`feat(menu): 菜单树接口`、`docs(db): 补索引说明`
- 里程碑打 tag：`v0.1.0-M1`
- 数据库改表**只能写 Flyway 迁移**，不用 DBeaver 手工改结构
