# watercraft uptime heartbeat
# 每 5 分钟检查本机 API，UP 就向 Healthchecks 报平安，DOWN 就请求 /fail。
# URL 存放在 D:\watercraft\heartbeat-url.txt（不进仓库）。

$ErrorActionPreference = 'Stop'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$root = 'D:\watercraft'
$log = Join-Path $root 'logs\heartbeat.log'
$urlFile = Join-Path $root 'heartbeat-url.txt'
$api = 'http://127.0.0.1:8082/api/health'

if (-not (Test-Path $urlFile)) { throw "缺少 $urlFile" }
$url = (Get-Content $urlFile -Raw).Trim()

$ok = $false
try {
    $h = Invoke-RestMethod -Uri $api -TimeoutSec 5
    $ok = ($h.data.status -eq 'UP')
}
catch {
    $ok = $false
}

$target = if ($ok) { $url } else { "$url/fail" }

$result = ''
try {
    $r = Invoke-WebRequest -Uri $target -UseBasicParsing -TimeoutSec 10
    $result = "http=$($r.StatusCode)"
}
catch {
    $result = "error=$($_.Exception.Message)"
}

Add-Content -Path $log -Value "$(Get-Date -Format s) api=$(if ($ok) { 'UP' } else { 'DOWN' }) ping=$result"

# 日志只保留最近 200 行左右，避免无限增长
try {
    if ((Get-Item $log).Length -gt 200KB) {
        Get-Content $log -Tail 200 | Set-Content $log
    }
}
catch { }
