#Requires -RunAsAdministrator
<#
.SYNOPSIS
    服务器侧更新脚本：替换 jar / 前端 dist，重启服务，失败自动回滚。
    由开发机的 deploy-windows.ps1 通过 SSH 调用。

.PARAMETER JarPath
    新 jar 在服务器上的路径，默认 D:\watercraft\downloads\app-new.jar

.PARAMETER WebTarPath
    新前端 dist 的 tar.gz，默认 D:\watercraft\downloads\web-new.tar.gz
#>
param(
    [string]$JarPath = 'D:\watercraft\downloads\app-new.jar',
    [string]$WebTarPath = 'D:\watercraft\downloads\web-new.tar.gz'
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$root = 'D:\watercraft'
$healthUrl = 'http://127.0.0.1:8082/api/health'

if (-not (Test-Path $JarPath)) { throw "找不到新 jar：$JarPath" }
if (-not (Test-Path $WebTarPath)) { throw "找不到新前端包：$WebTarPath" }

function Wait-Api([int]$Seconds = 120) {
    for ($i = 0; $i -lt $Seconds; $i += 2) {
        Start-Sleep -Seconds 2
        try {
            $h = Invoke-RestMethod -Uri $healthUrl -TimeoutSec 3
            if ($h.data.status -eq 'UP') { return $h }
        } catch { }
    }
    return $null
}

Write-Host '==> 停止 Web / API'
Stop-Service 'watercraft-web' -Force -ErrorAction SilentlyContinue
Stop-Service 'watercraft-api' -Force -ErrorAction SilentlyContinue
Start-Sleep -Seconds 2

Write-Host '==> 备份当前版本'
Copy-Item "$root\app\app.jar" "$root\app\app.jar.prev" -Force
if (Test-Path "$root\web.prev") { Remove-Item "$root\web.prev" -Recurse -Force }
if (Test-Path "$root\web") { Move-Item "$root\web" "$root\web.prev" }

Write-Host '==> 替换文件'
Copy-Item $JarPath "$root\app\app.jar" -Force
New-Item -ItemType Directory -Force "$root\web" | Out-Null
& "$env:SystemRoot\System32\tar.exe" -xzf $WebTarPath -C "$root\web"
if ($LASTEXITCODE -ne 0) { throw '解压前端包失败' }

Write-Host '==> 启动 API'
Start-Service 'watercraft-api'
$health = Wait-Api 120
if (-not $health) {
    Write-Host '!! API 健康检查失败，回滚' -ForegroundColor Red
    Get-Content "$root\logs\watercraft-api.out.log" -Tail 60 -ErrorAction SilentlyContinue
    Stop-Service 'watercraft-api' -Force -ErrorAction SilentlyContinue
    Copy-Item "$root\app\app.jar.prev" "$root\app\app.jar" -Force
    if (Test-Path "$root\web.prev") {
        Remove-Item "$root\web" -Recurse -Force
        Move-Item "$root\web.prev" "$root\web"
    }
    Start-Service 'watercraft-api'
    Start-Service 'watercraft-web'
    throw '发布失败，已回滚到上一版本'
}

Write-Host '==> 启动 Web'
Start-Service 'watercraft-web'
Start-Sleep -Seconds 2
$page = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/' -UseBasicParsing -TimeoutSec 10
$viaWeb = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/health' -TimeoutSec 10

Write-Host "    index=$($page.StatusCode) api=$($viaWeb.data.status) db=$($viaWeb.data.database)"
Write-Host '==> 更新完成'
Get-Service 'watercraft-pg', 'watercraft-api', 'watercraft-web' | Select-Object Name, Status | Format-Table -AutoSize
