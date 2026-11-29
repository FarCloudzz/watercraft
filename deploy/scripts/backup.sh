#!/usr/bin/env bash
# =============================================================================
# 每日备份：数据库 pg_dump + 上传目录 tar，保留 14 天
# 由 remote-deploy.sh 安装到 deploy 用户的 crontab：
#   0 3 * * * /opt/watercraft/scripts/backup.sh >> /opt/watercraft/backups/backup.log 2>&1
#
# 注意：备份默认写在同一个磁盘上，只能防"误删/迁移出错"，防不了硬盘损坏。
#      重要数据请再定期拷到别的机器或网盘（见 README「异地备份」）。
# =============================================================================
set -euo pipefail

cd "${APP_DIR:-/opt/watercraft}"
set -a
# shellcheck disable=SC1091
. ./.env
set +a

dir="${BACKUP_DIR:-/opt/watercraft/backups}"
mkdir -p "$dir"
ts="$(date +%Y%m%d-%H%M%S)"

db_part="$dir/db-$ts.dump.part"
up_part="$dir/uploads-$ts.tgz.part"

echo "==> 导出数据库"
if ! docker compose exec -T db pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB" >"$db_part"; then
  rm -f "$db_part"
  echo "数据库备份失败" >&2
  exit 1
fi
mv "$db_part" "${db_part%.part}"

echo "==> 打包上传目录"
if ! docker compose exec -T api tar -czf - -C /app uploads >"$up_part"; then
  rm -f "$up_part"
  echo "上传目录备份失败（api 是否在运行？）" >&2
  exit 1
fi
mv "$up_part" "${up_part%.part}"

# 只保留 14 天
find "$dir" -maxdepth 1 -type f \( -name 'db-*.dump' -o -name 'uploads-*.tgz' \) -mtime +14 -delete

printf '%s ok db=%s uploads=%s\n' \
  "$(date '+%F %T')" "$(basename "${db_part%.part}")" "$(basename "${up_part%.part}")" \
  >>"$dir/backup.log"

echo "备份完成：$dir"
