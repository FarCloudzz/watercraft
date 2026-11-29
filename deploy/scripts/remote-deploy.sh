#!/usr/bin/env bash
# =============================================================================
# 在服务器上执行：同步发布包 → 构建镜像 → 滚动启动 → 健康检查 → 失败回滚
# 由 deploy.ps1 通过 ssh 调用，原则上不需要手工执行。
#   bash remote-deploy.sh /tmp/watercraft-stage
# =============================================================================
set -euo pipefail

STAGE="${1:?用法: remote-deploy.sh <暂存目录>}"
APP_DIR="${APP_DIR:-/opt/watercraft}"
HEALTH_URL="http://127.0.0.1/api/health"

command -v docker >/dev/null 2>&1 || { echo "服务器没装 docker" >&2; exit 1; }
docker compose version >/dev/null 2>&1 || {
  echo "缺少 docker compose 插件（Ubuntu 24.04：apt install docker-compose-v2）" >&2
  exit 1
}

echo "==> 同步文件到 $APP_DIR"
mkdir -p "$APP_DIR"
# 旧的 artifacts 必须删掉：dist/assets 里都是带哈希的文件名，
# 不删会让镜像里不断堆积历史版本的前端 chunk。
rm -rf "$APP_DIR/artifacts"
cp -a "$STAGE"/. "$APP_DIR"/
chmod 600 "$APP_DIR/.env"
chmod +x "$APP_DIR"/scripts/*.sh
# Windows 上编辑过的文件可能带 CRLF；.env 带 \r 会让后面的 . ./.env 读进脏值
sed -i 's/\r$//' "$APP_DIR/.env"
cd "$APP_DIR"

if ! grep -qE '^JWT_SECRET=.{32,}' .env; then
  echo "警告：.env 里的 JWT_SECRET 不足 32 字节，后端可能启动失败" >&2
fi

# 以后启用 Cloudflare Tunnel 时，只要 .env 里有 token，就自动带上 overlay，
# 否则 `up --remove-orphans` 会把手工启动的 tunnel 容器当孤儿删掉。
COMPOSE=(docker compose)
if grep -qE '^CLOUDFLARE_TUNNEL_TOKEN=.{8,}' .env 2>/dev/null; then
  COMPOSE=(docker compose -f docker-compose.yml -f docker-compose.tunnel.yml)
  echo "==> 检测到 CLOUDFLARE_TUNNEL_TOKEN，启用 tunnel overlay"
fi

echo "==> 记录当前镜像（失败时回滚用）"
prev=0
if docker image inspect watercraft-api:latest >/dev/null 2>&1; then
  docker tag watercraft-api:latest watercraft-api:rollback
  docker tag watercraft-web:latest watercraft-web:rollback 2>/dev/null || true
  prev=1
fi

echo "==> 准备数据库镜像"
"${COMPOSE[@]}" pull db || echo "警告：拉取 db 镜像失败，尝试使用本地缓存"

echo "==> 构建 API / Web 镜像"
"${COMPOSE[@]}" build api web

echo "==> 启动容器"
"${COMPOSE[@]}" up -d --remove-orphans

echo "==> 等待健康检查（最多 3 分钟）"
ok=0
for _ in $(seq 1 90); do
  if "${COMPOSE[@]}" exec -T web wget -qO- "$HEALTH_URL" 2>/dev/null | grep -q '"status":"UP"'; then
    ok=1
    break
  fi
  sleep 2
done

if [ "$ok" -ne 1 ]; then
  echo "!! 健康检查失败，最后 80 行日志：" >&2
  "${COMPOSE[@]}" logs --tail=80 api web >&2 || true
  if [ "$prev" -eq 1 ]; then
    echo "==> 回滚到上一个镜像" >&2
    docker tag watercraft-api:rollback watercraft-api:latest
    docker tag watercraft-web:rollback watercraft-web:latest 2>/dev/null || true
    "${COMPOSE[@]}" up -d --remove-orphans || true
  fi
  exit 1
fi

# 每日 03:00 备份，只在第一次部署时安装
if command -v crontab >/dev/null 2>&1; then
  if ! crontab -l 2>/dev/null | grep -qF "$APP_DIR/scripts/backup.sh"; then
    {
      crontab -l 2>/dev/null || true
      echo "0 3 * * * $APP_DIR/scripts/backup.sh >> $APP_DIR/backups/backup.log 2>&1"
    } | crontab -
    echo "==> 已安装每日 03:00 备份任务"
  fi
fi

docker image prune -f >/dev/null 2>&1 || true

echo "==> 部署完成"
"${COMPOSE[@]}" ps
