#Requires -RunAsAdministrator
<#
.SYNOPSIS
    在 Windows 服务器上注册 watercraft 的三个服务（PostgreSQL / API / Web）。
    首次安装和以后改配置都可以重复执行。

.DESCRIPTION
    前置条件（由安装流程准备好）：
      D:\watercraft\pgsql         PostgreSQL 19 二进制
      D:\watercraft\pgdata        数据目录（已 initdb，UTF8）
      D:\watercraft\jdk21         Temurin 21
      D:\watercraft\caddy\caddy.exe
      D:\watercraft\app\app.jar
      D:\watercraft\web\          前端 dist
      D:\watercraft\app-db-password.txt
      D:\watercraft\bin\WinSW-x64.exe

    本脚本会生成 jwt-secret.txt、Caddyfile、两个 WinSW XML，
    然后安装并启动 watercraft-api / watercraft-web，放行 8080。
#>

$ErrorActionPreference = 'Continue'
$ProgressPreference = 'SilentlyContinue'
$root = 'D:\watercraft'

function Write-Step($text) { Write-Host "`n==> $text" -ForegroundColor Cyan }

Write-Step '检查前置文件'
$required = @(
    "$root\jdk21\bin\java.exe",
    "$root\caddy\caddy.exe",
    "$root\app\app.jar",
    "$root\web\index.html",
    "$root\app-db-password.txt",
    "$root\downloads\WinSW-x64.exe",
    "$root\pgsql\bin\pg_ctl.exe"
)
$missing = $required | Where-Object { -not (Test-Path $_) }
if ($missing) { throw "缺少文件：`n$($missing -join "`n")" }

$appPw = (Get-Content "$root\app-db-password.txt" -Raw).Trim()

Write-Step '生成 JWT 密钥（已存在则复用）'
$jwtFile = "$root\jwt-secret.txt"
if (-not (Test-Path $jwtFile)) {
    $bytes = New-Object byte[] 48
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $jwt = [Convert]::ToBase64String($bytes).Replace('+', '-').Replace('/', '_').TrimEnd('=')
    Set-Content -Path $jwtFile -Value $jwt -NoNewline -Encoding ASCII
}
$jwt = (Get-Content $jwtFile -Raw).Trim()

Write-Step '写 Caddyfile'
$caddyfile = @'
{
    admin off
    auto_https off
}
:8080 {
    encode gzip
    handle /api/* {
        reverse_proxy 127.0.0.1:8082
    }
    handle {
        root * D:/watercraft/web
        try_files {path} /index.html
        file_server
    }
}
'@
Set-Content -Path "$root\caddy\Caddyfile" -Value $caddyfile -Encoding ASCII

Write-Step '写 WinSW 服务配置'
$apiXml = @"
<service>
  <id>watercraft-api</id>
  <name>watercraft API</name>
  <description>watercraft Spring Boot API</description>
  <executable>D:\watercraft\jdk21\bin\java.exe</executable>
  <arguments>-Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8 -XX:MaxRAMPercentage=50 -XX:+ExitOnOutOfMemoryError -jar D:\watercraft\app\app.jar</arguments>
  <workingdirectory>D:\watercraft\app</workingdirectory>
  <env name="SPRING_PROFILES_ACTIVE" value="docker"/>
  <env name="SERVER_ADDRESS" value="127.0.0.1"/>
  <env name="SPRING_DATASOURCE_URL" value="jdbc:postgresql://127.0.0.1:5432/watercraft?currentSchema=public"/>
  <env name="SPRING_DATASOURCE_USERNAME" value="watercraft"/>
  <env name="SPRING_DATASOURCE_PASSWORD" value="$appPw"/>
  <env name="JWT_SECRET" value="$jwt"/>
  <env name="WATERCRAFT_STORAGE_ROOT" value="D:\watercraft\uploads"/>
  <logpath>D:\watercraft\logs</logpath>
  <log mode="roll-by-size">
    <sizeThreshold>10240</sizeThreshold>
    <keepFiles>5</keepFiles>
  </log>
  <onfailure action="restart" delay="10 sec"/>
</service>
"@
Set-Content -Path "$root\bin\watercraft-api.xml" -Value $apiXml -Encoding UTF8

$webXml = @"
<service>
  <id>watercraft-web</id>
  <name>watercraft Web</name>
  <description>watercraft Caddy static files and reverse proxy</description>
  <executable>D:\watercraft\caddy\caddy.exe</executable>
  <arguments>run --config D:\watercraft\caddy\Caddyfile --adapter caddyfile</arguments>
  <workingdirectory>D:\watercraft\caddy</workingdirectory>
  <logpath>D:\watercraft\logs</logpath>
  <log mode="roll-by-size">
    <sizeThreshold>10240</sizeThreshold>
    <keepFiles>5</keepFiles>
  </log>
  <onfailure action="restart" delay="10 sec"/>
</service>
"@
Set-Content -Path "$root\bin\watercraft-web.xml" -Value $webXml -Encoding UTF8

Copy-Item "$root\downloads\WinSW-x64.exe" "$root\bin\watercraft-api.exe" -Force
Copy-Item "$root\downloads\WinSW-x64.exe" "$root\bin\watercraft-web.exe" -Force

Write-Step '安装服务'
foreach ($name in 'watercraft-api', 'watercraft-web') {
    if (Get-Service $name -ErrorAction SilentlyContinue) {
        Write-Host "    $name 已存在，先卸载重建"
        & "$root\bin\$name.exe" stop 2>&1 | Out-Null
        Start-Sleep -Seconds 1
        & "$root\bin\$name.exe" uninstall 2>&1 | Out-Null
        Start-Sleep -Seconds 1
    }
    & "$root\bin\$name.exe" install 2>&1 | Out-String
    if (-not (Get-Service $name -ErrorAction SilentlyContinue)) { throw "$name 安装失败" }
}

Write-Step '设置启动依赖与失败重启'
sc.exe config watercraft-api depend= watercraft-pg | Out-Null
sc.exe config watercraft-web depend= watercraft-api | Out-Null
foreach ($svc in 'watercraft-api', 'watercraft-web', 'watercraft-pg') {
    sc.exe failure $svc reset= 86400 actions= restart/5000/restart/10000/restart/30000 | Out-Null
}

Write-Step '放行 8080'
if (-not (Get-NetFirewallRule -Name 'watercraft-web-8080' -ErrorAction SilentlyContinue)) {
    New-NetFirewallRule -Name 'watercraft-web-8080' -DisplayName 'watercraft web 8080' `
        -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow | Out-Null
}

Write-Step '启动 PostgreSQL'
if ((Get-Service 'watercraft-pg' -ErrorAction SilentlyContinue).Status -ne 'Running') {
    Start-Service 'watercraft-pg'
}

Write-Step '启动 API'
Start-Service 'watercraft-api'
$health = $null
for ($i = 0; $i -lt 45; $i++) {
    Start-Sleep -Seconds 2
    try {
        $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8082/api/health' -TimeoutSec 3
        if ($health.data.status -eq 'UP') { break }
    } catch { }
}
Write-Host "    api status=$($health.data.status) database=$($health.data.database)"
if ($health.data.status -ne 'UP') {
    Get-Content "$root\logs\watercraft-api.out.log" -Tail 40 -ErrorAction SilentlyContinue
    throw 'API 健康检查未通过'
}

Write-Step '启动 Web'
Start-Service 'watercraft-web'
Start-Sleep -Seconds 3
$viaWeb = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/health' -TimeoutSec 5
$page = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/' -UseBasicParsing -TimeoutSec 5
Write-Host "    web->api status=$($viaWeb.data.status)"
Write-Host "    index.html status=$($page.StatusCode) bytes=$($page.Content.Length)"

Write-Step '服务状态'
Get-Service 'watercraft-pg', 'watercraft-api', 'watercraft-web' | Select-Object Name, Status, StartType | Format-Table -AutoSize
