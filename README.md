# watercraft

[![CI](https://github.com/FarCloudzz/watercraft/actions/workflows/ci.yml/badge.svg)](https://github.com/FarCloudzz/watercraft/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

> 清水（Water）的个人站点 —— **博客 · 知识库 · 作品集 · 后台管理**

`watercraft` 由旧的 [`mySystem_PC/waterWiki`](../mySystem_PC/waterWiki) 重构而来：

- **视觉语言保留** —— Aurora 渐变背景（仅首页开场页）、Inspira UI 风格组件、深色模式。
  导航经历「磁吸放大的 Dock」→「底部图标栏」→ 最终改为常规**顶部导航栏**（sticky + 移动端汉堡菜单），所有栏目直接进 header。
- **工程结构整体重写** —— 单文件巨石页拆分，组件分为「设计系统 / 业务 / 布局 / 页面」四层；接口层、路由层、状态层全部重做。
- **补齐后端** —— JDK 21 + Spring Boot 3.5 + PostgreSQL 19，含 RBAC 后台与内容管理。

原项目保留在 `../mySystem_PC/waterWiki` 作为只读参考实现，不再演进。

## 技术栈

| 层 | 选型 |
| --- | --- |
| 前端 | Vue 3.5 · Vite 6 · TypeScript 5.8 · Pinia · vue-router 4 |
| UI | Element Plus 2.11 · Tailwind CSS 3.4 · motion-v · 自研 Inspira 组件 |
| 后端 | JDK 21 · Spring Boot 3.5.16 · Spring Security · MyBatis-Plus 3.5.18.1 · Flyway 11.7.2 |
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
| [06 · 分支与发布流程](docs/06-分支与发布流程.md) | 分支命名、提交/PR 规范、tag 发布、热修与回滚 |

## 进度

- [x] **M0-1** 仓库初始化、目录规划、设计文档
- [x] **M0-2** 后端骨架：聚合 POM + 四模块、启动类、统一响应/异常、Flyway V1–V3（20 张业务表 + 种子数据）、`GET /api/health`
- [x] **M0-3** 前端骨架：Vite 6 + TS 5.8 + Tailwind 3.4 + Element Plus + Pinia + vue-router，首页调 `/api/health` 打通前后端链路
- [x] **M1** 认证 + RBAC + 动态菜单 + 列元数据：JWT 登录、`/menus/routes` 动态注册、AdminLayout、菜单管理 CRUD、`v-perm` 指令
- [ ] **M2** 内容域后端（博客 / Wiki / 站点内容）
- [ ] **M3** 站点前台迁移
- [ ] **M4** 博客与 Wiki 阅读 / 编辑
- [ ] **M5** 后台完善
- [ ] **M6** 上线打磨

## 快速开始

### 后端

```bash
cd backend
# 首次：建库（只需一次，见 docs/05 §2.3），并把 application-local.yml.example 复制为 application-local.yml 填密码
mvn -DskipTests clean package
java -jar watercraft-api/target/watercraft-api-0.1.0-SNAPSHOT.jar
# 或开发态热启动
mvn -pl watercraft-api -am spring-boot:run
```

跑测试需要独立测试库（见 [docs/05 §5.5](docs/05-开发路线图.md)）：

```sql
CREATE DATABASE watercraft_test OWNER watercraft ENCODING 'UTF8' TEMPLATE template0;
```

```bash
mvn test        # Markdown 渲染/消毒单测 + 数据库链路冒烟测试
```

验证：

```bash
curl http://localhost:8082/api/health
# {"code":200,"message":"ok","data":{"application":"watercraft","status":"UP",
#  "database":"UP","databaseVersion":"PostgreSQL 19.0 ...","publicTableCount":21,...}}
```

Flyway 会在启动时自动执行 `watercraft-dao/src/main/resources/db/migration` 下的迁移，无需手工建表。

### 前端

```bash
cd frontend
pnpm install
pnpm dev        # http://localhost:5173
pnpm build      # vue-tsc 类型检查 + 打包
```

`/api` 已由 Vite 代理到 `http://127.0.0.1:8082`（**不做 rewrite**，因为后端 context-path 就是 `/api`）。

> 打开 `http://127.0.0.1:5173` 或 `http://localhost:5173` 都可以（dev server 绑在 `0.0.0.0`）。

#### 手机 / 局域网访问

同一 Wi-Fi 下的手机直接打开：

```
http://<你电脑的局域网 IP>:5173
```

查 IP：

```powershell
Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -notlike '127.*' }
```

两个前提：

1. **防火墙放行入站 TCP 5173**。本机已加规则 `watercraft vite dev (5173)`（覆盖 Public/Private/Domain）。
   删除：`Remove-NetFirewallRule -DisplayName 'watercraft vite dev (5173)'`
2. **后端只监听 `127.0.0.1`**（见 `application.yml` 的 `server.address`）。手机上的 `/api` 请求由
   Vite 代理转发到本机 8082，所以后台接口不会暴露在局域网里——密码还是默认的 `123456`，暴露不合适。
   部署到服务器时用 `SERVER_ADDRESS=0.0.0.0` 覆盖。

> 如果手机打不开：确认手机和电脑在同一网段（本例 `192.168.31.x`）；
> 有些路由器开了「AP 隔离 / 访客网络」，会直接禁止设备互访。

## 部署（家用服务器）

当前线上是家里的 **Windows 11 笔记本 + 原生服务**（PostgreSQL 19 + Spring Boot + Caddy），
重启不需要登录、服务自动恢复。完整说明见 [deploy/windows/README.md](deploy/windows/README.md)。

```powershell
cd watercraft
.\deploy\windows\deploy-windows.ps1 -Target watercraft            # 日常发布
.\deploy\windows\deploy-windows.ps1 -Target watercraft -SkipBuild # 只用现有产物重发
```

Docker 方案（`deploy/README.md`、`docker-compose.yml`）保留给 Linux 服务器 / 以后迁移；
Windows 上 Docker Desktop 需要桌面登录会话，不适合无人值守。

## 约定

- 分支：`main` 受保护；功能分支 `feat/m1-auth`、`fix/menu-tree`
- 提交：`feat(menu): 菜单树接口`、`docs(db): 补索引说明`
- 里程碑 / 生产发布打 tag：`v0.1.0`、`v0.2.0`
- 数据库改表**只能写 Flyway 迁移**，不用 DBeaver 手工改结构

## License

代码以 [MIT](LICENSE) 协议开源；文章、笔记、图片等**站点内容**的版权归作者所有，不在 MIT 范围内。

变更记录见 [CHANGELOG.md](CHANGELOG.md)，安全问题见 [SECURITY.md](SECURITY.md)。
