#Requires -Version 5.1
<#
.SYNOPSIS
    watercraft Windows 服务器一键发布：开发机构建 → scp → 服务器替换并重启 → 健康检查/回滚。

.DESCRIPTION
    与 Linux 的 deploy.ps1 平行，适用于 Windows 原生服务部署（PostgreSQL + API + Caddy）。
    构建在临时目录里进行，不会和本机正在运行的 8082 开发后端抢 jar。

.PARAMETER Target
    ~/.ssh/config 里的 Host 别名，默认 watercraft。

.PARAMETER SkipBuild
    跳过 mvn / pnpm，直接用 deploy/artifacts 或现有产物发布。

.EXAMPLE
    .\deploy-windows.ps1 -Target watercraft

.EXAMPLE
    .\deploy-windows.ps1 -Target watercraft -SkipBuild
#>
[CmdletBinding()]
param(
    [string]$Target = 'watercraft',
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

$Repo      = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$Backend   = Join-Path $Repo 'backend'
$Frontend  = Join-Path $Repo 'frontend'
$Artifacts = Join-Path $Repo 'deploy\artifacts'
$Stage     = Join-Path $env:TEMP 'wc-win-stage'

function Assert-Command([string]$Name) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if (-not $cmd) { throw "找不到命令 $Name" }
    return $cmd
}

function Remove-LocalConfig([string]$JarPath) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::Open($JarPath, 'Update')
    try {
        $entry = $zip.GetEntry('BOOT-INF/classes/application-local.yml')
        if ($entry) { $entry.Delete(); Write-Host '    已从 jar 中移除 application-local.yml' }
    }
    finally { $zip.Dispose() }
}

Write-Host ''
Write-Host '=== watercraft Windows 发布 ===' -ForegroundColor Cyan
Write-Host "目标：$Target"

Assert-Command ssh | Out-Null
Assert-Command scp | Out-Null
Assert-Command tar | Out-Null

$commit = 'unknown'; $ref = 'unknown'; $dirty = $false
if (Get-Command git -ErrorAction SilentlyContinue) {
    $commit = (& git -C $Repo rev-parse --short HEAD 2>$null | Out-String).Trim()
    $ref = (& git -C $Repo describe --tags --always --dirty 2>$null | Out-String).Trim()
    $dirty = [bool]((& git -C $Repo status --porcelain 2>$null) -join '')
}
if ($dirty) { Write-Host '警告：工作区有未提交改动，线上版本会标记为 dirty' -ForegroundColor Yellow }
Write-Host "版本：$ref（commit $commit）"

Write-Host '[0/4] 检查 SSH'
& ssh -o BatchMode=yes -o ConnectTimeout=8 $Target 'echo ok' 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) { throw "连不上 $Target，先确认 ssh $Target 免密可用" }

if (-not $SkipBuild) {
    Write-Host '[1/4] 构建后端（临时目录，mvn -Pdocker）'
    $mvn = Assert-Command 'mvn'
    $build = Join-Path $env:TEMP 'wc-win-build'
    Remove-Item $build -Recurse -Force -ErrorAction SilentlyContinue
    Copy-Item $Backend $build -Recurse -Force
    Remove-Item "$build\target", "$build\watercraft-api\target", "$build\watercraft-common\target", "$build\watercraft-dao\target", "$build\watercraft-service\target" -Recurse -Force -ErrorAction SilentlyContinue
    Push-Location $build
    try {
        & $mvn.Source -Pdocker -DskipTests clean package
        if ($LASTEXITCODE -ne 0) { throw '后端构建失败' }
    }
    finally { Pop-Location }
    $jar = Get-ChildItem "$build\watercraft-api\target" -Filter 'watercraft-api-*.jar' |
        Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1
    if (-not $jar) { throw '没找到构建出的 jar' }

    Write-Host '[1/4] 构建前端（vue-tsc + vite）'
    $pnpm = Get-Command 'pnpm.cmd' -ErrorAction SilentlyContinue
    if (-not $pnpm) { $pnpm = Assert-Command 'pnpm' }
    Push-Location $Frontend
    try {
        & $pnpm.Source build
        if ($LASTEXITCODE -ne 0) { throw '前端构建失败' }
    }
    finally { Pop-Location }
}
else {
    Write-Host '[1/4] 跳过构建'
    $jar = Get-Item (Join-Path $Artifacts 'app.jar') -ErrorAction SilentlyContinue
}

Write-Host '[2/4] 收集产物'
New-Item -ItemType Directory -Force $Stage | Out-Null
if (-not $jar) { throw '没有可用 jar' }
Copy-Item $jar.FullName (Join-Path $Stage 'app-new.jar') -Force
Remove-LocalConfig (Join-Path $Stage 'app-new.jar')

if (-not (Test-Path (Join-Path $Frontend 'dist\index.html'))) { throw '前端 dist 不存在' }
Remove-Item (Join-Path $Stage 'web-new.tar.gz') -Force -ErrorAction SilentlyContinue
& tar -czf (Join-Path $Stage 'web-new.tar.gz') -C (Join-Path $Frontend 'dist') .
if ($LASTEXITCODE -ne 0) { throw '打包前端失败' }

@(
    "ref=$ref",
    "commit=$commit",
    "dirty=$dirty",
    "built=$(Get-Date -Format s)",
    "by=$env:USERNAME@$env:COMPUTERNAME"
) | Set-Content (Join-Path $Stage 'version.txt') -Encoding ASCII

Write-Host '[3/4] 上传到服务器'
foreach ($pair in @(
        @{ Local = 'app-new.jar'; Remote = 'D:/watercraft/downloads/app-new.jar' },
        @{ Local = 'web-new.tar.gz'; Remote = 'D:/watercraft/downloads/web-new.tar.gz' },
        @{ Local = 'version.txt'; Remote = 'D:/watercraft/version.txt' },
        @{ Local = 'update-app.ps1'; Remote = 'D:/watercraft/bin/update-app.ps1' })) {
    $localPath = if ($pair.Local -eq 'update-app.ps1') { Join-Path $PSScriptRoot 'update-app.ps1' } else { Join-Path $Stage $pair.Local }
    & scp -q $localPath "${Target}:$($pair.Remote)"
    if ($LASTEXITCODE -ne 0) { throw "上传失败：$($pair.Local)" }
}

Write-Host '[4/4] 服务器替换并重启'
& ssh -o BatchMode=yes $Target "powershell -NoProfile -ExecutionPolicy Bypass -File D:\watercraft\bin\update-app.ps1"
if ($LASTEXITCODE -ne 0) { throw '服务器更新失败（已尝试自动回滚）' }

Write-Host ''
Write-Host '=== 发布完成 ===' -ForegroundColor Green
Write-Host "线上版本：$ref（commit $commit）"
Write-Host '访问：http://<服务器IP>:8080'
