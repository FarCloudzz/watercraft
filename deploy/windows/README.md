# Windows 原生部署（当前生产环境）

这台笔记本是 **Windows 11 家庭中文版**，当前线上跑的是 Windows 原生服务，不是 Docker。

## 为什么不用 Docker

Windows 上的 Docker Desktop 必须有一个**已登录的桌面会话**才会启动容器。笔记本当服务器时，
重启/断电后没人登录，Docker 就不会自己起来。改用 Windows 服务后，`Automatic` 启动方式
让 PostgreSQL / API / Caddy 在开机后直接运行，不依赖任何人登录。已经实测重启验证。

Docker 那套编排（`deploy/docker-compose.yml`）保留着，以后换 Linux 或云服务器可以直接用。

## 架构

```
浏览器/手机 ──:8080──> Caddy ──/api──> Spring Boot 127.0.0.1:8082 ──> PostgreSQL 127.0.0.1:5432
                        └─ 前端 dist（D:\watercraft\web）
```

只有 Caddy 监听 `0.0.0.0:8080`；API 和数据库都只绑 `127.0.0.1`，局域网无法直接连。

## 目录与服务

| 内容 | 路径 | 服务名 | 启动方式 |
| --- | --- | --- | --- |
| PostgreSQL 19 | `D:\watercraft\pgsql`，数据 `D:\watercraft\pgdata` | `watercraft-pg` | 自动 |
| Temurin JDK 21 | `D:\watercraft\jdk21` | — | — |
| 后端 jar | `D:\watercraft\app\app.jar` | `watercraft-api` | 自动（WinSW 包装） |
| Caddy | `D:\watercraft\caddy\caddy.exe` + `Caddyfile` | `watercraft-web` | 自动（WinSW 包装） |
| 前端 dist | `D:\watercraft\web` | — | — |
| 上传文件 | `D:\watercraft\uploads` | — | — |
| 日志 | `D:\watercraft\logs` | — | — |
| 备份 | `D:\watercraft\backups` | 计划任务 `watercraft-backup` | 每天 03:00 |
| 密钥 | `D:\watercraft\*.txt`（仅 Administrators/SYSTEM 可读） | — | — |

密钥文件：

- `admin-password.txt` —— 后台 `admin` 的登录密码（已从默认 `123456` 改成随机强密码）
- `app-db-password.txt` —— 应用连数据库的密码
- `pg-super-password.txt` —— PostgreSQL `postgres` 超级用户密码
- `jwt-secret.txt` —— JWT 签名密钥

> 这些文件丢了会很麻烦：数据库密码丢了要重建库，JWT 丢了所有人要重新登录。
> 建议抄到密码管理器。备份任务会把它们打进 `config-*.zip`。

## 日常发布

在开发机：

```powershell
cd D:\repo\mySystem\watercraft
.\deploy\windows\deploy-windows.ps1 -Target watercraft
```

流程：临时目录 `mvn -Pdocker package` + `pnpm build` → scp 到服务器 → 停 API/Web →
备份当前版本 → 替换 → 启动 API → 健康检查 → 启动 Web。失败会自动回滚上一版。

只想把现有产物再发一次（不重新编译）：

```powershell
.\deploy\windows\deploy-windows.ps1 -Target watercraft -SkipBuild
```

## 备份与恢复

计划任务 `watercraft-backup` 每天 03:00 生成：

```
D:\watercraft\backups\db-YYYYMMDD-HHMMSS.dump
D:\watercraft\backups\uploads-YYYYMMDD-HHMMSS.tgz
D:\watercraft\backups\config-YYYYMMDD-HHMMSS.zip
```

保留 14 天。手工触发：

```powershell
Start-ScheduledTask -TaskName watercraft-backup
Get-ChildItem D:\watercraft\backups
```

恢复数据库（会覆盖现有数据）：

```powershell
Stop-Service watercraft-api
$env:PGPASSWORD = Get-Content D:\watercraft\app-db-password.txt -Raw
& D:\watercraft\pgsql\bin\pg_restore.exe -U watercraft -h 127.0.0.1 -d watercraft `
    --clean --if-exists --no-owner --exit-on-error D:\watercraft\backups\db-XXXX.dump
Start-Service watercraft-api
```

恢复上传目录：

```powershell
& C:\Windows\System32\tar.exe -xzf D:\watercraft\backups\uploads-XXXX.tgz -C D:\watercraft
```

备份和服务在同一块 D 盘上，防不了硬盘损坏。建议每周把 `db-*.dump` 拷到开发机或网盘。

## 常用运维命令

```powershell
ssh watercraft
Get-Service watercraft-pg, watercraft-api, watercraft-web
Restart-Service watercraft-api
Get-Content D:\watercraft\logs\watercraft-api.out.log -Tail 50
Get-Content D:\watercraft\logs\watercraft-web.out.log -Tail 50
```

服务已经设置失败自动重启（`sc failure ... restart/5s/10s/30s`）。

## 以后公网访问

不要在路由器上把 8080 映射出去。用 Cloudflare Tunnel：

1. 下载 `cloudflared.exe`（Windows amd64）；
2. Cloudflare Zero Trust 建隧道，拿到 token；
3. 在笔记本上（管理员）执行：
   ```powershell
   .\cloudflared.exe service install <token>
   ```
4. 隧道 Public Hostname 指向 `http://127.0.0.1:8080`。

HTTPS、证书、DDoS 都在 Cloudflare 侧。建议再给 `/admin` 配一条 Access 策略（邮箱验证）。

## 排障

| 症状 | 处理 |
| --- | --- |
| 页面 502 | API 没起来：`Get-Service watercraft-api`、看 `logs\watercraft-api.out.log` |
| 启动报数据库密码错 | `app-db-password.txt` 和 `bin\watercraft-api.xml` 里的密码不一致，重跑 `setup-services.ps1` |
| 8080 被占用 | `Get-NetTCPConnection -LocalPort 8080`，停掉占用进程或改 Caddyfile |
| 改完配置不生效 | `Restart-Service watercraft-api` / `watercraft-web` |
| SSH 连不上 | sshd 已禁用密码登录，只能用开发机 `~/.ssh/watercraft_ed25519`；如果密钥丢了，用控制台登录 `deploy` 重新加公钥 |
| 服务没自启 | `Get-Service ... \| Select StartType` 必须是 `Automatic`；WinSW 配置在 `bin\*.xml` |

## 首次安装参考

如果以后要重装，顺序是：

1. 装 OpenSSH Server，建管理员 `deploy`，把开发机公钥写入
   `C:\ProgramData\ssh\administrators_authorized_keys`（见 `enable-ssh-fix.ps1`）；
2. 下载 PostgreSQL 19 binaries、Temurin 21、Caddy、WinSW 到 `D:\watercraft\downloads`；
3. `initdb -E UTF8 --locale=C`，注册 `watercraft-pg` 服务；
4. 解压 JDK / Caddy / 前端，放入 `app\app.jar`；
5. 跑 `setup-services.ps1`；
6. `deploy-windows.ps1 -WithData`（首次迁移旧库，当前脚本需手工恢复 dump）。

> 当前这台已经装好，日常只需要 `deploy-windows.ps1`。
