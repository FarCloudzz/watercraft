#!/usr/bin/env bash
# =============================================================================
# 把开发机导出的数据库 / 上传文件恢复到服务器（首次上线迁移旧数据用）
#
#   FORCE_RESTORE=1 bash restore-data.sh /tmp/watercraft.dump /tmp/watercraft-uploads.tgz
#
# 注意：会先停 API，再用 pg_restore --clean 覆盖整个 public schema。
#       dump 里带着 flyway_schema_history，恢复后 API 启动时 Flyway 会校验通过，
#       不会重复执行已经跑过的迁移。
# =============================================================================
set -euo pipefail

cd "${APP_DIR:-/opt/watercraft}"
dump="${1:?用法: restore-data.sh <db.dump> [uploads.tgz]}"
uploads="${2:-}"

set -a
# shellcheck disable=SC1091
. ./.env
set +a

echo "==> 检查目标库是否已有内容"
rows="$(docker compose exec -T db psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  -tAc 'select count(*) from blog_article' 2>/dev/null | tr -d '[:space:]' || true)"
if [ -n "${rows:-}" ] && [ "${rows:-0}" -gt 0 ] 2>/dev/null && [ "${FORCE_RESTORE:-0}" != "1" ]; then
  echo "目标库里已经有 $rows 篇文章，拒绝覆盖。确认要覆盖请加 FORCE_RESTORE=1。" >&2
  exit 1
fi

echo "==> 停止 API"
docker compose stop api

echo "==> 恢复数据库（覆盖 public schema）"
# --no-owner：避免因为角色名不同（比如 postgres / watercraft）报错
# --clean --if-exists：先删旧对象，保证和 dump 完全一致
docker compose exec -T db pg_restore \
  -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
  --clean --if-exists --no-owner --exit-on-error < "$dump"

echo "==> 启动 API"
docker compose start api

echo "==> 等待健康检查"
ok=0
for _ in $(seq 1 90); do
  if docker compose exec -T web wget -qO- http://127.0.0.1/api/health 2>/dev/null | grep -q '"status":"UP"'; then
    ok=1
    break
  fi
  sleep 2
done
if [ "$ok" -ne 1 ]; then
  echo "!! API 没起来，最后 80 行日志：" >&2
  docker compose logs --tail=80 api >&2 || true
  exit 1
fi

if [ -n "$uploads" ]; then
  echo "==> 恢复上传文件"
  docker compose cp "$uploads" api:/tmp/watercraft-uploads.tgz
  docker compose exec -T api sh -c \
    'mkdir -p /app/uploads && tar -xzf /tmp/watercraft-uploads.tgz -C /app && rm -f /tmp/watercraft-uploads.tgz'
fi

echo "==> 数据恢复完成"
