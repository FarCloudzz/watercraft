# Changelog

本项目使用 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 风格，
版本号遵循 [Semantic Versioning](https://semver.org/lang/zh-CN/)。

## [Unreleased]

## [0.1.0] - 2026-11-29

首个生产版本，部署在家里的 Windows 11 笔记本上。

### Added

- 博客、Wiki 知识库、作品集、生活记录、关于页与后台管理（RBAC、动态菜单、文章/Wiki/文件管理）
- 后端：JDK 21 + Spring Boot 3.5 + MyBatis-Plus + Flyway，PostgreSQL 19，JWT 认证
- 前端：Vue 3.5 + Vite 6 + TypeScript + Pinia + Element Plus + Tailwind
- Windows 原生服务部署：PostgreSQL / API / Caddy 三个开机自启服务（[deploy/windows](deploy/windows/README.md)）
- Linux/Docker 备选部署：compose + nginx + 一键发布（[deploy/README.md](deploy/README.md)）
- `deploy-windows.ps1`：构建、上传、重启、健康检查、失败自动回滚，并在服务器记录 `version.txt`
- 每日备份：数据库 dump + uploads + 服务配置/密钥，保留 14 天
- 分支与发布流程文档（[docs/06-分支与发布流程.md](docs/06-分支与发布流程.md)）

### Changed

- 登录页移除“默认账号 admin / 123456”提示
- 后端增加 `-Pdocker` 构建 profile，镜像/生产包不再包含 `application-local.yml`

### Security

- 生产 SSH 仅允许密钥登录（`PasswordAuthentication no`）
- 后台默认密码已更换为随机强密码
- 数据库只监听 `127.0.0.1`，通过 SSH 隧道访问
- 部署密钥、数据库密码、JWT 密钥仅在服务器本地，且 ACL 限制为 Administrators/SYSTEM

### Deployment

- 从旧开发库迁移 5566 篇文章、4 条 Wiki、4 个上传文件、2 个用户
- 实测重启后三个服务自动恢复，API/DB 健康检查通过

### Known Limitations

- M6 的 SEO（sitemap / prerender / meta）尚未完成
- 单实例部署，无评论、多作者、i18n
- 数据库无 down migration，回滚依赖备份恢复
