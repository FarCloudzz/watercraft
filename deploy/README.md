# watercraft 部署手册（Linux / Docker）

> **当前实际生产环境是 Windows 11 原生服务**（PostgreSQL + Java + Caddy），
> 见 [windows/README.md](windows/README.md)。本文件是 Docker 方案，
> 适用于 Linux 服务器，或以后从这台 Windows 笔记本迁移过去。

目标：把 `watercraft` 跑在家里一台闲置笔记本上，开发机一条命令发布，局域网可访问，
以后需要时再挂到公网。

```
浏览器 / 手机
   │  http://<笔记本IP>:8080
   ▼
web (nginx)  ──/api──▶  api (Spring Boot 8082)  ──▶  db (PostgreSQL 19)
   └─ 托管前端 dist        └─ jar 由开发机编译            └─ 数据卷 pgdata
```

- 只有 `web` 映射宿主机端口，`db` / `api` 只在 Docker 内网，数据库不会暴露到局域网。
- 笔记本上不装 JDK / Node / Maven：jar 和 dist 都在开发机编好再传过去。
- 密钥全部在 `deploy/.env`（不进 Git，首次发布自动生成随机值）。

---

## 0. 你需要准备

| 东西 | 说明 |
| --- | --- |
| 闲置笔记本 | 建议 4 核 / 8GB 内存以上；装 **Ubuntu Server 24.04 LTS**（不要桌面版） |
| U 盘 | 用 [Rufus](https://rufus.ie/) 或 [Ventoy](https://www.ventoy.net/) 写 Ubuntu Server ISO |
| 网线 | 比 Wi-Fi 稳；笔记本插网线，路由器里给它做 DHCP 静态保留 |
| 域名（可选） | 只有以后要公网访问才需要 |

> 为什么推荐 Linux 而不是 Windows：Docker Desktop 需要用户登录桌面才会启动，笔记本合盖/重启后
> 服务不会自己起来；Ubuntu 上 Docker 是系统服务，开机即跑，SSH 也是原生的。
> 如果必须保留 Windows，见文末「方案 B」。

---

## 1. 笔记本装系统

用 U 盘启动安装 Ubuntu Server 24.04，关键选择：

1. **用户名填 `deploy`**（后面所有脚本都按这个用户写）。
2. 勾选 **Install OpenSSH server**。
3. 勾选 **Import SSH key from GitHub**，用户名填 `FarCloudzz`（仓库 remote 是
   `git@github.com:FarCloudzz/watercraft.git`，只要开发机的 `~/.ssh/id_rsa` 已加到 GitHub，
   装完就能直接免密登录）。

装完重启，记下 IP（登录后 `hostname -I`）。建议在路由器里把这个 MAC 绑定成固定 IP，
否则以后 IP 变了要改 `~/.ssh/config`。

---

## 2. 初始化服务器（只做一次）

在开发机上传脚本并执行：

```powershell
scp D:\repo\mySystem\watercraft\deploy\scripts\laptop-bootstrap.sh deploy@192.168.31.50:/tmp/
ssh deploy@192.168.31.50 "sudo bash /tmp/laptop-bootstrap.sh"
```

脚本会：装 `openssh-server` / `docker.io` / `docker-compose-v2`，建 `deploy` 用户并加入
`docker` 组，防火墙只开 22 + 8080，**禁用合盖休眠和系统睡眠**（笔记本当服务器最容易踩的坑），
并把 `/opt/watercraft` 的属主设成 `deploy`（后续发布不需要 sudo）。

> 注意：Docker 发布端口时会自己写 iptables，**绕过 ufw**。所以 8080 的实际可达范围由
> `WEB_BIND`（默认 `0.0.0.0`）和路由器决定，不是 ufw 决定。想让这台机器只有本机能访问，
> 把 `.env` 里的 `WEB_BIND` 改成 `127.0.0.1`。

如果安装系统时没导入 GitHub 公钥，把开发机公钥作为参数传进去：

```powershell
$key = Get-Content "$env:USERPROFILE\.ssh\id_rsa.pub" -Raw
ssh deploy@192.168.31.50 "sudo bash /tmp/laptop-bootstrap.sh '$($key.Trim())'"
```

执行完**退出重登**（`docker` 组权限要重新登录才生效），验证：

```bash
docker run --rm hello-world
docker compose version
```

---

## 3. 配置开发机 SSH

在 `C:\Users\<你>\.ssh\config` 追加：

```
Host watercraft
    HostName 192.168.31.50
    User deploy
    IdentityFile ~/.ssh/id_rsa
    ServerAliveInterval 30
```

验证（必须**不输密码**就能进，发布脚本用 `BatchMode`）：

```powershell
ssh watercraft "hostname -I && docker compose version"
```

> 想在外面也能连：在笔记本和手机/电脑上都装 [Tailscale](https://tailscale.com/)，
> `sudo tailscale up --ssh`，然后 `ssh deploy@watercraft` 走内网穿透，
> 不用在路由器上开任何端口。公网建站仍建议走 Cloudflare Tunnel（见 §8）。

---

## 4. 首次部署

```powershell
cd D:\repo\mySystem\watercraft
.\deploy\scripts\deploy.ps1 -Target watercraft
```

脚本做四件事：`mvn -Pdocker package` → `pnpm build` → 打包 `deploy/` → scp 到服务器，
由服务器的 `remote-deploy.sh` 构建镜像、启动、做健康检查（失败自动回滚上一个镜像）。

首次执行会：

- 生成 `deploy/.env`（32 位随机数据库密码 + 48 字节 JWT 密钥）——**请备份这个文件**；
- 拉取 `postgres:19-alpine`、`eclipse-temurin:21-jre-alpine`、`nginx:stable-alpine` 基础镜像；
- 首次启动时 Flyway 自动建表 + 灌种子数据（约 30 秒）。

打开 `http://<笔记本IP>:8080`，默认账号 **admin / 123456**，登录后第一件事就是改密码。

> 发布时如果本机还开着开发用的后端（8082 端口），`mvn clean` 会因 jar 被占用而失败。
> `deploy.ps1` 会先检测并给出提示，停掉本地后端再发即可。

如果提示执行策略禁止运行脚本：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\scripts\deploy.ps1 -Target watercraft
```

服务器上确认：

```bash
ssh watercraft "cd /opt/watercraft && docker compose ps"
ssh watercraft "docker compose -f /opt/watercraft/docker-compose.yml logs --tail=50 api"
```

---

## 5. 迁移现有数据（5566 篇文章 + 上传图片）

开发机上的 `watercraft` 库有 78MB 数据，首次上线要搬过去：

```powershell
.\deploy\scripts\deploy.ps1 -Target watercraft -WithData
```

它会：

1. 本机 `pg_dump -Fc`（密码从 `application-local.yml` 读取，读不到会提示输入）；
2. 打包 `backend/uploads`；
3. 先正常发布，再停 API、`pg_restore --clean` 覆盖数据库、恢复上传目录、重启 API。

> `--clean` 是**覆盖**语义。第二次再跑 `-WithData` 会把服务器上的新数据冲掉，
> 日常发布不要带这个参数。

如果只想手工做一次：

```powershell
$env:PGPASSWORD = "本地库密码"
& "D:\Program Files\PostgreSQL\19\bin\pg_dump.exe" -U watercraft -d watercraft -Fc -f .\deploy\artifacts\watercraft.dump
scp .\deploy\artifacts\watercraft.dump watercraft:/tmp/
ssh watercraft "FORCE_RESTORE=1 bash /opt/watercraft/scripts/restore-data.sh /tmp/watercraft.dump"
```

---

## 6. 日常发布与回滚

```powershell
# 改完代码，一条命令上线
.\deploy\scripts\deploy.ps1 -Target watercraft
```

- 只改前端/后端也能全量重发，耗时主要在 `mvn package`（约 1 分钟）。
- 不想重新构建、只把现有 `deploy/artifacts` 再发一次：加 `-SkipBuild`。
- 发布失败时 `remote-deploy.sh` 会自动把 `watercraft-api:rollback` / `watercraft-web:rollback`
  重新打回 `latest` 并重启，终端会打印失败日志尾部。
- 手工回滚：

```bash
ssh watercraft
cd /opt/watercraft
docker tag watercraft-api:rollback watercraft-api:latest
docker tag watercraft-web:rollback watercraft-web:latest
docker compose up -d
```

数据库结构变更只走 Flyway 迁移（`watercraft-dao/src/main/resources/db/migration`），
发布时 API 启动会自动执行；**不要手工改服务器上的表结构**，否则 Flyway 校验会失败。

---

## 7. 备份与恢复

首次部署成功时会在 `deploy` 用户下装好 crontab：

```
0 3 * * * /opt/watercraft/scripts/backup.sh >> /opt/watercraft/backups/backup.log 2>&1
```

- 每天 03:00 导出 `pg_dump -Fc` + `uploads` 压缩包到 `/opt/watercraft/backups/`，保留 14 天。
- 这个备份和数据库在**同一块硬盘**上，只能防误操作，防不了硬盘坏。
  重要数据建议每周手动拷一份到另一台机器 / 网盘（`scp watercraft:/opt/watercraft/backups/*.dump .`）。

手工恢复：

```bash
ssh watercraft
cd /opt/watercraft
docker compose stop api
docker compose exec -T db pg_restore -U watercraft -d watercraft --clean --if-exists --no-owner \
  < backups/db-20261129-030000.dump
docker compose start api
```

```bash
# 恢复上传文件
docker compose cp backups/uploads-20261129-030000.tgz api:/tmp/
docker compose exec -T api tar -xzf /tmp/uploads-20261129-030000.tgz -C /app
```

也可以用 `scripts/restore-data.sh`（带"已有数据拒绝覆盖"的保护）。

---

## 8. 以后要公网访问

家里宽带一般是 NAT，没有公网 IP，**不要**在路由器上把 8080 直接映射出去
（明文 HTTP + 默认账号 = 被扫到就沦陷）。推荐 Cloudflare Tunnel：

1. 域名托管到 Cloudflare；
2. Zero Trust → Networks → Tunnels 新建隧道，复制 token；
3. 把 `CLOUDFLARE_TUNNEL_TOKEN=...` 写进**开发机**的 `deploy/.env`，再正常跑一次
   `deploy.ps1`。`remote-deploy.sh` 检测到 token 会自动叠加 `docker-compose.tunnel.yml`，
   以后每次发布都不会把 tunnel 容器当孤儿删掉；
4. 隧道里加 Public Hostname：`watercraft.你的域名.com` → `http://web:80`。

已经手工启动过 tunnel 的话，也可以在服务器上执行：

```bash
cd /opt/watercraft
docker compose -f docker-compose.yml -f docker-compose.tunnel.yml up -d
```

HTTPS、证书、DDoS 防护都在 Cloudflare 侧，源站不用开任何入站端口。
建议再给 `/admin` 配一条 Cloudflare Access 策略（邮箱验证），后台只让自己进。

其它方案：frp（需要一台有公网 IP 的 VPS 中转）、Tailscale Funnel（简单但域名不受控）。

---

## 9. 排障

| 症状 | 原因 / 处理 |
| --- | --- |
| `docker compose up` 卡在拉镜像 | 国内访问 Docker Hub 慢。给 `/etc/docker/daemon.json` 配 `registry-mirrors`（找当前可用的镜像加速地址），`sudo systemctl restart docker` 后重试 |
| 端口被占用 | 改 `/opt/watercraft/.env` 的 `WEB_PORT`，再 `docker compose up -d` |
| 页面 502 | API 没起来：`docker compose logs --tail=100 api`，多半是 `.env` 密码和数据库卷不匹配（卷已初始化后改密码不会生效） |
| 重启后数据"没了" | 数据库卷挂错路径。PostgreSQL 18+ 必须挂 `/var/lib/postgresql`，不是 `/var/lib/postgresql/data` |
| 上传图片 403/500 | `uploads` 卷属主不对；重建卷 `docker compose down -v`（会清数据）或把容器内 `/app/uploads` chown 给 app 用户 |
| Flyway `checksum mismatch` | 改过已经执行过的迁移文件。恢复原文件，或新增一个迁移来修正 |
| 服务器半夜断连 | 合盖休眠没关干净：`systemctl status sleep.target`，确认 `masked`；检查 `/etc/systemd/logind.conf.d/` |
| 磁盘满了 | `docker system df`；`docker image prune -a`、`docker builder prune`；备份保留天数调小 |

---

## 10. 安全清单（公网前必须做）

- [ ] 改掉 `admin / 123456`，给 `deploy` 用户设一个强密码（或只允许密钥登录）
- [ ] 确认 `deploy/.env` 里的 `JWT_SECRET` 是随机值（脚本已自动生成），且没提交到 Git
- [ ] 只通过 Tunnel 暴露 80，不映射 8080 到公网（路由器里也不要给这台机做端口转发）
- [ ] `sshd_config` 设 `PasswordAuthentication no`、`PermitRootLogin no`（先确认密钥能登录）
- [ ] 定期 `sudo apt update && sudo apt upgrade`，重启后用 `docker compose ps` 确认容器都起来了
- [ ] 每隔一段时间做一次"恢复演练"：拿备份在新库恢复一遍，确认真的能用

---

## 方案 B：必须保留 Windows

可行但更折腾，适合不想重装系统的场景：

1. Windows 11 开启 WSL2，装 Ubuntu 24.04（`wsl --install -d Ubuntu-24.04`），启用 systemd；
2. 在 WSL 里按 §2 装 Docker Engine（不要用 Docker Desktop，它需要用户登录桌面）；
3. Windows 侧启用 OpenSSH Server：
   ```powershell
   Add-WindowsCapability -Online -Name OpenSSH.Server~~~~0.0.1.0
   Set-Service sshd -StartupType Automatic; Start-Service sshd
   ```
4. 开机自启：任务计划程序里建"计算机启动时"任务，运行
   `wsl.exe -d Ubuntu-24.04 -u root -e true`（systemd 会把 docker 拉起来），
   再配置自动登录（`netplwiz`）。
5. 端口转发：WSL 的 IP 每次重启会变，需要 `netsh interface portproxy` 脚本刷新，
   或者让 Docker 发布到 `0.0.0.0` 后用 Windows 防火墙限制来源网段。

结论：能重装就装 Ubuntu Server，省掉上面 4 步和以后所有"重启后服务没起来"的排查。

---

## 目录说明

```
deploy/
├── docker-compose.yml        # db + api + web 编排
├── docker-compose.tunnel.yml # 公网阶段叠加的 cloudflared
├── .env.example              # 密钥模板（真正的 .env 不进 Git）
├── api.Dockerfile            # 运行 jar
├── web.Dockerfile            # nginx + dist
├── nginx/default.conf        # SPA 回退 + /api 反代 + 缓存策略
├── artifacts/                # 构建产物（gitignore）
└── scripts/
    ├── laptop-bootstrap.sh   # 服务器一次性初始化
    ├── deploy.ps1            # 开发机一键发布
    ├── remote-deploy.sh      # 服务器侧构建/启动/健康检查/回滚
    ├── restore-data.sh       # 恢复数据库与上传目录
    └── backup.sh             # 每日备份（cron 调用）
```
