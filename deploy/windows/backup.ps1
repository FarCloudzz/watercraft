#Requires -RunAsAdministrator
<#
.SYNOPSIS
    watercraft Windows 服务器每日备份。
    由计划任务 watercraft-backup 每天 03:00 以 SYSTEM 身份调用。

.DESCRIPTION
    备份内容：
      db-<时间>.dump       PostgreSQL 自定义格式备份
      uploads-<时间>.tgz   上传目录
      config-<时间>.zip    WinSW XML / Caddyfile / 各类密码与 JWT 密钥

    保留 14 天。备份和服务在同一块 D 盘上，只能防误操作；
    重要数据请定期再拷到别的机器（见 deploy/README.md）。
#>

$ErrorActionPreference = 'Stop'
$root = 'D:\watercraft'
$dir = Join-Path $root 'backups'
New-Item -ItemType Directory -Force $dir | Out-Null

$ts = Get-Date -Format 'yyyyMMdd-HHmmss'
$log = Join-Path $dir 'backup.log'

try {
    $env:PGPASSWORD = (Get-Content (Join-Path $root 'app-db-password.txt') -Raw).Trim()

    Write-Host '==> pg_dump'
    $dump = Join-Path $dir "db-$ts.dump"
    & (Join-Path $root 'pgsql\bin\pg_dump.exe') -U watercraft -h 127.0.0.1 -Fc -Z 6 -f $dump
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $dump)) { throw 'pg_dump 失败' }

    Write-Host '==> uploads'
    $uploads = Join-Path $dir "uploads-$ts.tgz"
    & "$env:SystemRoot\System32\tar.exe" -czf $uploads -C $root uploads
    if ($LASTEXITCODE -ne 0) { throw 'uploads 打包失败' }

    Write-Host '==> 配置与密钥'
    $config = Join-Path $dir "config-$ts.zip"
    $configItems = @()
    $configItems += Get-ChildItem (Join-Path $root 'bin') -Filter '*.xml' -ErrorAction SilentlyContinue
    $configItems += Get-Item (Join-Path $root 'caddy\Caddyfile') -ErrorAction SilentlyContinue
    $configItems += Get-ChildItem $root -Filter '*.txt' -ErrorAction SilentlyContinue
    if ($configItems.Count -gt 0) {
        Compress-Archive -Path $configItems.FullName -DestinationPath $config -Force
    }

    # 备份文件同样只让管理员和 SYSTEM 读
    Get-ChildItem $dir -File | ForEach-Object {
        icacls.exe $_.FullName /inheritance:r /grant:r '*S-1-5-32-544:F' /grant:r '*S-1-5-18:F' | Out-Null
    }

    # 保留 14 天
    $cutoff = (Get-Date).AddDays(-14)
    Get-ChildItem $dir -File | Where-Object {
        $_.LastWriteTime -lt $cutoff -and $_.Name -match '^(db-.*\.dump|uploads-.*\.tgz|config-.*\.zip)$'
    } | Remove-Item -Force

    $sizeMB = [math]::Round(((Get-Item $dump).Length + (Get-Item $uploads).Length) / 1MB, 1)
    Add-Content -Path $log -Value "$(Get-Date -Format s) OK db=$([IO.Path]::GetFileName($dump)) uploads=$([IO.Path]::GetFileName($uploads)) size=${sizeMB}MB"
    Write-Host "备份完成，$sizeMB MB"
}
catch {
    Add-Content -Path $log -Value "$(Get-Date -Format s) FAILED $($_.Exception.Message)"
    throw
}
finally {
    Remove-Item Env:\PGPASSWORD -ErrorAction SilentlyContinue
}
