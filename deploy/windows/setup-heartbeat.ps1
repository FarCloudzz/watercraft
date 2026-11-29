#Requires -RunAsAdministrator
<#
.SYNOPSIS
    注册 watercraft 的 Healthchecks 心跳任务。

.DESCRIPTION
    每 5 分钟检查本机 API：
      - UP   -> 请求 Healthchecks Ping URL
      - DOWN -> 请求 <URL>/fail，立即告警
      - 整机宕机/断网 -> 没有心跳，Healthchecks 宽限期后告警

    首次使用：
      .\setup-heartbeat.ps1 -PingUrl "https://hc-ping.com/xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"

    事先在 Healthchecks 新建 check：Period = 5 minutes，Grace = 10 minutes。
#>
param(
    [Parameter(Mandatory = $true)]
    [string]$PingUrl
)

$ErrorActionPreference = 'Stop'
$root = 'D:\watercraft'
$bin = Join-Path $root 'bin'

New-Item -ItemType Directory -Force $bin | Out-Null
Copy-Item (Join-Path $PSScriptRoot 'heartbeat.ps1') (Join-Path $bin 'heartbeat.ps1') -Force

Set-Content -Path (Join-Path $root 'heartbeat-url.txt') -Value $PingUrl -NoNewline -Encoding ASCII
icacls.exe (Join-Path $root 'heartbeat-url.txt') /inheritance:r /grant:r '*S-1-5-32-544:F' /grant:r '*S-1-5-18:F' | Out-Null

$cmd = @"
@echo off
"C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -File "$bin\heartbeat.ps1"
"@
Set-Content -Path (Join-Path $bin 'heartbeat.cmd') -Value $cmd -Encoding ASCII

$action = New-ScheduledTaskAction -Execute (Join-Path $bin 'heartbeat.cmd')
$trigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) `
    -RepetitionInterval (New-TimeSpan -Minutes 5) -RepetitionDuration (New-TimeSpan -Days 3650)
$principal = New-ScheduledTaskPrincipal -UserId 'SYSTEM' -LogonType ServiceAccount -RunLevel Highest
Register-ScheduledTask -TaskName 'watercraft-heartbeat' -Action $action -Trigger $trigger -Principal $principal -Force | Out-Null

Start-ScheduledTask -TaskName 'watercraft-heartbeat'
Start-Sleep -Seconds 5

Get-ScheduledTaskInfo -TaskName 'watercraft-heartbeat' | Select-Object LastRunTime, LastTaskResult, NextRunTime | Format-List
Get-Content (Join-Path $root 'logs\heartbeat.log') -Tail 3 -ErrorAction SilentlyContinue
