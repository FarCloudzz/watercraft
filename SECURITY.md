# Security Policy

## Supported Versions

| Version | Supported |
| --- | --- |
| `main` / `0.1.x` | ✅ |

本项目是个人站点，只有 `main` 分支和最新 tag 会得到修复。

## Reporting a Vulnerability

请**不要**在公开 issue 里贴漏洞细节、密钥或数据库内容。

优先使用 GitHub 的私密报告渠道：

- 仓库 **Security** 标签 → **Advisories** → **Report a vulnerability**

如果该入口不可用，请开一个不含敏感信息的 issue，说明“需要私下联系”，维护者会回复。

## Secrets

- 仓库不包含任何生产密码、私钥或 `.env`；`deploy/.env`、`deploy/artifacts/` 已在 `.gitignore` 中排除。
- 生产密钥只存在于服务器 `D:\watercraft\*.txt` 和 WinSW 配置中，权限限制为 Administrators / SYSTEM。
- 如果怀疑密钥泄露：更换 `admin` 密码、数据库密码和 `JWT_SECRET`，重启 `watercraft-api`，并检查服务器登录日志。
