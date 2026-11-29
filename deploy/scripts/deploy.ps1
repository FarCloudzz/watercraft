#Requires -Version 5.1
<#
.SYNOPSIS
    watercraft 一键发布：开发机编译 → 打包 → scp → 服务器构建镜像并重启 → 健康检查

.DESCRIPTION
    服务器只需要 Docker；JDK / Node / Maven 都留在开发机。
    首次运行会自动生成 deploy/.env（随机数据库密码 + JWT 密钥），请自行备份。

.PARAMETER Target
    ~/.ssh/config 里的 Host 别名（默认 watercraft），或 user@ip 形式。

.PARAMETER WebPort
    服务器对外端口，默认 8080。只在首次生成 .env 时生效，之后改 .env。

.PARAMETER SkipBuild
    跳过 mvn / pnpm 构建，直接用 deploy/artifacts 里现有产物重新发布。

.PARAMETER WithData
    发布完成后，把本机 PostgreSQL 的 watercraft 库和 backend/uploads 迁到服务器。
    只在首次上线用；会覆盖服务器上的数据。

.PARAMETER DbPassword
    本机 watercraft 数据库密码。不传则从 application-local.yml 读取，读不到再提示输入。

.EXAMPLE
    .\deploy.ps1 -Target watercraft

.EXAMPLE
    .\deploy.ps1 -Target watercraft -WithData
#>
[CmdletBinding()]
param(
    [string]$Target = 'watercraft',
    [int]$WebPort = 8080,
    [switch]$SkipBuild,
    [switch]$WithData,
    [string]$DbPassword = ''
)

$ErrorActionPreference = 'Stop'

$Repo      = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path   # watercraft/
$DeployDir = Join-Path $Repo 'deploy'
$Artifacts = Join-Path $DeployDir 'artifacts'
$Backend   = Join-Path $Repo 'backend'
$Frontend  = Join-Path $Repo 'frontend'

function Assert-Command([string]$Name) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if (-not $cmd) {
        throw "找不到命令 '$Name'。Windows 10/11 自带 ssh/scp/tar；mvn 和 pnpm 需要已安装并在 PATH 中。"
    }
    return $cmd
}

function Invoke-External([string]$File, [string[]]$Arguments, [string]$WorkDir) {
    Push-Location $WorkDir
    try {
        & $File @Arguments
        if ($LASTEXITCODE -ne 0) {
            throw ("$File 执行失败（exit $LASTEXITCODE）")
        }
    }
    finally {
        Pop-Location
    }
}

function Invoke-Ssh([string]$Command) {
    & ssh -o BatchMode=yes -o ConnectTimeout=10 $Target $Command
    if ($LASTEXITCODE -ne 0) {
        throw "SSH 执行失败：$Command"
    }
}

function New-Secret([int]$ByteCount) {
    $buf = New-Object byte[] $ByteCount
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($buf) } finally { $rng.Dispose() }
    # base64url：避免 + / = 在 .env、JDBC URL 里被特殊处理
    return [Convert]::ToBase64String($buf).Replace('+', '-').Replace('/', '_').TrimEnd('=')
}

function Find-PgTool([string]$Name) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($root in @(
            'C:\Program Files\PostgreSQL',
            'D:\Program Files\PostgreSQL',
            'C:\Program Files (x86)\PostgreSQL')) {
        if (-not (Test-Path $root)) { continue }
        $hit = Get-ChildItem $root -Directory |
            Sort-Object { [int](($_.Name -split '\.')[0]) } -Descending |
            ForEach-Object { Join-Path $_.FullName "bin\$Name" } |
            Where-Object { Test-Path $_ } |
            Select-Object -First 1
        if ($hit) { return $hit }
    }
    throw "找不到 $Name，请把 PostgreSQL 的 bin 目录加入 PATH。"
}

function Get-DevDbPassword {
    if ($DbPassword) { return $DbPassword }
    $yml = Join-Path $Backend 'watercraft-api\src\main\resources\application-local.yml'
    if (Test-Path $yml) {
        $m = [regex]::Match((Get-Content $yml -Raw), 'password:\s*"([^"]+)"')
        if ($m.Success) {
            Write-Host "    从 application-local.yml 读取到本机数据库密码"
            return $m.Groups[1].Value
        }
    }
    $secure = Read-Host '    本机 watercraft 数据库密码' -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { return [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr) }
    finally { [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr) }
}

Write-Host ''
Write-Host '=== watercraft 发布 ===' -ForegroundColor Cyan
Write-Host "目标：$Target"

Assert-Command ssh | Out-Null
Assert-Command scp | Out-Null
Assert-Command tar | Out-Null

Write-Host '[0/4] 检查 SSH 连通性'
& ssh -o BatchMode=yes -o ConnectTimeout=8 $Target 'echo ok' 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw "连不上 $Target。先在 ~/.ssh/config 里配好 Host，并确认 `ssh $Target` 能免密登录（见 deploy/README.md）。"
}

# ---------------------------------------------------------------------------
# 1. 构建
# ---------------------------------------------------------------------------
if (-not $SkipBuild) {
    Write-Host '[1/4] 构建后端（mvn -Pdocker，排除 application-local.yml）'
    $mvn = Assert-Command 'mvn'
    # 本地开发后端还在跑的时候，target 里的 jar 被 JVM 占用，mvn clean 会直接失败。
    $busy = Get-NetTCPConnection -LocalPort 8082 -State Listen -ErrorAction SilentlyContinue
    if ($busy) {
        throw '本机 8082 有后端在运行，jar 被占用，mvn clean 会失败。先停掉本地后端再发布（或加 -SkipBuild 直接用现有产物）。'
    }
    Invoke-External $mvn.Source @('-Pdocker', '-DskipTests', 'clean', 'package') $Backend

    Write-Host '[1/4] 构建前端（vue-tsc + vite build）'
    $pnpm = Get-Command 'pnpm.cmd' -ErrorAction SilentlyContinue
    if (-not $pnpm) { $pnpm = Assert-Command 'pnpm' }
    Invoke-External $pnpm.Source @('build') $Frontend
}
else {
    Write-Host '[1/4] 跳过构建，使用现有 artifacts'
}

# ---------------------------------------------------------------------------
# 2. 收集产物 + 准备 .env
# ---------------------------------------------------------------------------
Write-Host '[2/4] 收集产物'
New-Item -ItemType Directory -Force -Path $Artifacts | Out-Null

$jar = Get-ChildItem (Join-Path $Backend 'watercraft-api\target') -Filter 'watercraft-api-*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notlike '*.original' } |
    Select-Object -First 1
if (-not $jar) { throw '没找到后端 jar，先去掉 -SkipBuild 重新构建。' }
$jarPath = Join-Path $Artifacts 'app.jar'
Copy-Item $jar.FullName $jarPath -Force

# 双保险：-Pdocker 已经排除 application-local.yml，但 -SkipBuild 时可能拿到旧 jar。
# 镜像里绝不应该带开发库密码。
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($jarPath, 'Update')
try {
    $entry = $zip.GetEntry('BOOT-INF/classes/application-local.yml')
    if ($entry) {
        $entry.Delete()
        Write-Host '    已从镜像 jar 中移除 application-local.yml' -ForegroundColor Yellow
    }
}
finally {
    $zip.Dispose()
}

$dist = Join-Path $Frontend 'dist'
if (-not (Test-Path (Join-Path $dist 'index.html'))) { throw '没找到前端 dist/index.html，先去掉 -SkipBuild 重新构建。' }
Remove-Item (Join-Path $Artifacts 'dist') -Recurse -Force -ErrorAction SilentlyContinue
Copy-Item $dist (Join-Path $Artifacts 'dist') -Recurse

$envFile = Join-Path $DeployDir '.env'
if (-not (Test-Path $envFile)) {
    $lines = @(
        'COMPOSE_PROJECT_NAME=watercraft',
        'TZ=Asia/Shanghai',
        "WEB_PORT=$WebPort",
        'WEB_BIND=0.0.0.0',
        '',
        'POSTGRES_DB=watercraft',
        'POSTGRES_USER=watercraft',
        "POSTGRES_PASSWORD=$(New-Secret 24)",
        "JWT_SECRET=$(New-Secret 48)"
    )
    [System.IO.File]::WriteAllText($envFile, (($lines -join "`n") + "`n"), (New-Object System.Text.UTF8Encoding($false)))
    Write-Host "    已生成 $envFile（随机密码与密钥）——请备份，不要提交到 Git" -ForegroundColor Yellow
}
else {
    Write-Host "    使用现有 $envFile"
}

# ---------------------------------------------------------------------------
# 3. 打包上传
# ---------------------------------------------------------------------------
Write-Host '[3/4] 上传发布包'
$pkg = Join-Path $env:TEMP 'watercraft-deploy.tar.gz'
Remove-Item $pkg -Force -ErrorAction SilentlyContinue

& tar -czf $pkg -C $DeployDir `
    'docker-compose.yml' 'docker-compose.tunnel.yml' '.env' 'api.Dockerfile' 'web.Dockerfile' 'nginx' 'scripts' `
    'artifacts/app.jar' 'artifacts/dist'
if ($LASTEXITCODE -ne 0) { throw '打包失败（tar）' }

& scp -q $pkg "${Target}:/tmp/watercraft-deploy.tar.gz"
if ($LASTEXITCODE -ne 0) { throw "scp 失败，确认 ssh ${Target} 可用" }

# ---------------------------------------------------------------------------
# 4. 服务器构建 + 启动
# ---------------------------------------------------------------------------
Write-Host '[4/4] 服务器构建并重启（首次会拉取基础镜像，可能几分钟）'
Invoke-Ssh "rm -rf /tmp/watercraft-stage && mkdir -p /tmp/watercraft-stage && tar -xzf /tmp/watercraft-deploy.tar.gz -C /tmp/watercraft-stage && sed -i 's/\r`$//' /tmp/watercraft-stage/scripts/*.sh && bash /tmp/watercraft-stage/scripts/remote-deploy.sh /tmp/watercraft-stage"

# ---------------------------------------------------------------------------
# 可选：迁移本机数据
# ---------------------------------------------------------------------------
if ($WithData) {
    Write-Host ''
    Write-Host '=== 迁移本机数据到服务器 ===' -ForegroundColor Cyan

    $pgDump = Find-PgTool 'pg_dump.exe'
    $dump = Join-Path $Artifacts 'watercraft.dump'
    $uploadsTgz = Join-Path $Artifacts 'uploads.tgz'

    Write-Host '    导出本机数据库（pg_dump -Fc）'
    $DbPassword = Get-DevDbPassword
    $env:PGPASSWORD = $DbPassword
    try {
        & $pgDump -U watercraft -h 127.0.0.1 -p 5432 -d watercraft -Fc -Z 6 -f $dump
        if ($LASTEXITCODE -ne 0) { throw 'pg_dump 失败' }
    }
    finally {
        Remove-Item Env:\PGPASSWORD -ErrorAction SilentlyContinue
    }

    Write-Host '    打包上传目录'
    & tar -czf $uploadsTgz -C (Join-Path $Backend) 'uploads'
    if ($LASTEXITCODE -ne 0) { throw '打包 uploads 失败' }

    Write-Host '    上传并恢复（会先停 API）'
    & scp -q $dump "${Target}:/tmp/watercraft.dump"
    if ($LASTEXITCODE -ne 0) { throw 'scp 数据库 dump 失败' }
    & scp -q $uploadsTgz "${Target}:/tmp/watercraft-uploads.tgz"
    if ($LASTEXITCODE -ne 0) { throw 'scp uploads 失败' }

    Invoke-Ssh "FORCE_RESTORE=1 bash /opt/watercraft/scripts/restore-data.sh /tmp/watercraft.dump /tmp/watercraft-uploads.tgz"
}

# ---------------------------------------------------------------------------
# 结果
# ---------------------------------------------------------------------------
$ip = ''
try {
    $ip = (& ssh -o BatchMode=yes -o ConnectTimeout=5 $Target 'hostname -I' 2>$null | Out-String).Trim().Split(' ')[0]
}
catch { }

Write-Host ''
Write-Host '=== 完成 ===' -ForegroundColor Green
if ($ip) { Write-Host "访问：http://${ip}:$WebPort" } else { Write-Host "访问：http://<服务器局域网IP>:$WebPort" }
Write-Host '首次登录：admin / 123456（登录后立刻改密码）'
