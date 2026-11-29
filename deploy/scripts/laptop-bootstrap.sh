#!/usr/bin/env bash
# =============================================================================
# 家用服务器一次性初始化（Ubuntu Server 22.04 / 24.04）
#
# 在笔记本上执行：
#   sudo bash laptop-bootstrap.sh
# 或者带上开发机的公钥（不在 Ubuntu 安装器里导入 GitHub 公钥时用）：
#   sudo bash laptop-bootstrap.sh "ssh-ed25519 AAAA... your@pc"
#
# 做四件事：
#   1. 装 openssh-server / docker / compose，建 deploy 用户，加入 docker 组
#   2. 防火墙只放行 22 与 8080（注意：Docker 会绕过 ufw，见 README）
#   3. 笔记本当服务器：合盖不休眠、禁用睡眠
#   4. /opt/watercraft 归 deploy 所有，后续发布不需要 sudo
# =============================================================================
set -euo pipefail

PUBKEY="${1:-}"

if [ "$(id -u)" -ne 0 ]; then
  echo "请用 sudo 运行：sudo bash $0" >&2
  exit 1
fi

export DEBIAN_FRONTEND=noninteractive

echo "==> 安装基础软件"
apt-get update
apt-get install -y --no-install-recommends \
  openssh-server ufw curl ca-certificates tzdata cron \
  docker.io docker-compose-v2

echo "==> 时区 / 主机名"
timedatectl set-timezone Asia/Shanghai
hostnamectl set-hostname watercraft

echo "==> 创建 deploy 用户"
if ! id deploy >/dev/null 2>&1; then
  adduser --disabled-password --gecos "" deploy
fi
usermod -aG sudo deploy
usermod -aG docker deploy

if [ -n "$PUBKEY" ]; then
  install -d -m 700 -o deploy -g deploy /home/deploy/.ssh
  touch /home/deploy/.ssh/authorized_keys
  if ! grep -qxF "$PUBKEY" /home/deploy/.ssh/authorized_keys; then
    echo "$PUBKEY" >> /home/deploy/.ssh/authorized_keys
  fi
  chown deploy:deploy /home/deploy/.ssh/authorized_keys
  chmod 600 /home/deploy/.ssh/authorized_keys
fi

echo "==> 启动 SSH / Docker / cron"
systemctl enable --now ssh
systemctl enable --now docker
systemctl enable --now cron

echo "==> 防火墙（22 + 8080）"
ufw default deny incoming
ufw default allow outgoing
ufw allow 22/tcp comment 'ssh'
ufw allow 8080/tcp comment 'watercraft web'
ufw --force enable

echo "==> 笔记本合盖不休眠"
install -d /etc/systemd/logind.conf.d
cat >/etc/systemd/logind.conf.d/10-watercraft-lid.conf <<'EOF'
[Login]
HandleLidSwitch=ignore
HandleLidSwitchExternalPower=ignore
HandleLidSwitchDocked=ignore
EOF
systemctl restart systemd-logind || true
# 服务器不需要睡眠；mask 掉以后即使有人误触也不会挂起
systemctl mask sleep.target suspend.target hibernate.target hybrid-sleep.target

echo "==> 应用目录"
install -d -o deploy -g deploy /opt/watercraft
install -d -o deploy -g deploy /opt/watercraft/backups

echo
echo "============================================================"
echo " 初始化完成。接下来："
echo "   1. 退出重登（docker 组权限要重新登录才生效）"
echo "   2. 在开发机执行： ssh deploy@<这台机器的局域网IP>"
echo "   3. 首次部署：     deploy.ps1 -Target watercraft"
echo "============================================================"
