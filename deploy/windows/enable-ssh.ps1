#Requires -RunAsAdministrator
<#
.SYNOPSIS
    在 Windows 笔记本上开启 SSH 服务，并写入开发机专用公钥。
    执行一次即可；之后开发机就能免密登录，不需要再碰笔记本键盘。

.DESCRIPTION
    做这些事：
      1. 安装并启动 OpenSSH Server（Windows 可选功能）
      2. 放行防火墙 22 端口
      3. 创建本地管理员 deploy（随机密码，屏幕上有显示，请抄下来）
      4. 把开发机公钥写入 administrators_authorized_keys（并修正 ACL）
      5. 关掉睡眠/休眠、合盖不动作、Wi-Fi 省电模式调成最高性能
      6. 打印 IP / 系统版本 / 账号，方便回传给开发机

.NOTES
    必须在“以管理员身份运行”的 PowerShell 里执行。
    如果 Add-WindowsCapability 失败（没有 Windows Update 网络），
    可到“设置 → 系统 → 可选功能 → 添加功能”里手动勾选 OpenSSH 服务器。
#>

$ErrorActionPreference = 'Stop'

# Get-LocalUser / Get-LocalGroup 只在 Windows PowerShell 5.1 里可靠，
# 在 PowerShell 7 里可能直接“不是可识别的 cmdlet”，所以自动切回去。
if ($PSVersionTable.PSEdition -eq 'Core') {
    Write-Host '检测到 PowerShell 7，切换到 Windows PowerShell 5.1 执行...' -ForegroundColor Yellow
    & "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -File $PSCommandPath
    exit $LASTEXITCODE
}

# 开发机生成的专用公钥（私钥在开发机 ~/.ssh/watercraft_ed25519，不进仓库）
$PubKey = 'ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIBhTFL0VnkjU7KqJDn2g3WO+nnQPWgufKUepnJmQM5w+ watercraft-deploy'
$DeployUser = 'deploy'

function Write-Step($text) { Write-Host "`n==> $text" -ForegroundColor Cyan }

Write-Step '检查管理员权限'
$principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    throw '请右键“以管理员身份运行”再执行本脚本。'
}

Write-Step '安装 OpenSSH Server（首次可能要 1-3 分钟）'
$cap = Get-WindowsCapability -Online | Where-Object { $_.Name -like 'OpenSSH.Server*' } | Select-Object -First 1
if (-not $cap) { throw '系统里找不到 OpenSSH.Server 可选功能。' }
if ($cap.State -ne 'Installed') {
    Add-WindowsCapability -Online -Name $cap.Name | Out-Null
}
Write-Host "    $($cap.Name) -> $((Get-WindowsCapability -Online -Name $cap.Name).State)"

Write-Step '启动 sshd 并设置开机自启'
Set-Service -Name sshd -StartupType Automatic
Start-Service -Name sshd
Write-Host "    sshd 状态：$((Get-Service sshd).Status)"

Write-Step '放行防火墙 22 端口'
# 不要用 OpenSSH-Server-In-TCP：系统装 OpenSSH 时已经建过同名规则，
# 再用同名新建会报 "Cannot create a file when that file already exists"。
$fwRule = 'watercraft-ssh-22'
if (-not (Get-NetFirewallRule -Name $fwRule -ErrorAction SilentlyContinue)) {
    New-NetFirewallRule -Name $fwRule -DisplayName 'watercraft SSH 22' `
        -Enabled True -Direction Inbound -Protocol TCP -Action Allow -LocalPort 22 | Out-Null
}
Get-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' -ErrorAction SilentlyContinue |
    Enable-NetFirewallRule -ErrorAction SilentlyContinue
Write-Host '    已放行 TCP 22'

Write-Step "创建管理员账号 $DeployUser"
if (-not (Get-LocalUser -Name $DeployUser -ErrorAction SilentlyContinue)) {
    $bytes = New-Object byte[] 18
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $plain = 'Wc-' + [Convert]::ToBase64String($bytes).TrimEnd('=')
    $secure = ConvertTo-SecureString $plain -AsPlainText -Force
    New-LocalUser -Name $DeployUser -Password $secure -PasswordNeverExpires -AccountNeverExpires `
        -Description 'watercraft 部署账号' | Out-Null
    $adminGroup = Get-LocalGroup -SID 'S-1-5-32-544'
    Add-LocalGroupMember -Group $adminGroup -Member $DeployUser
    Write-Host "    已创建。密码（只显示这一次，请抄下来）：$plain" -ForegroundColor Yellow
}
else {
    Write-Host '    账号已存在，跳过创建（不会改密码）'
}

Write-Step '写入开发机公钥'
$sshDir = Join-Path $env:ProgramData 'ssh'
if (-not (Test-Path $sshDir)) { New-Item -ItemType Directory -Path $sshDir | Out-Null }
$keyFile = Join-Path $sshDir 'administrators_authorized_keys'
if (-not (Test-Path $keyFile)) { New-Item -ItemType File -Path $keyFile | Out-Null }
$existing = Get-Content $keyFile -ErrorAction SilentlyContinue
if ($existing -notcontains $PubKey) {
    # 用 LF 追加：authorized_keys 里的 \r 有可能被 sshd 当成公钥内容的一部分
    [System.IO.File]::AppendAllText($keyFile, $PubKey + "`n", [System.Text.Encoding]::ASCII)
}
# 管理员公钥文件的 ACL 必须是“Administrators + SYSTEM”，否则 sshd 拒绝使用
icacls.exe $keyFile /inheritance:r /grant:r '*S-1-5-32-544:F' /grant:r '*S-1-5-18:F' | Out-Null
Write-Host '    已写入并修正 ACL'

Write-Step '重启 sshd 让配置生效'
Restart-Service -Name sshd

Write-Step '电源设置：不睡眠、不休眠、合盖不动作、Wi-Fi 高性能'
powercfg /change standby-timeout-ac 0 | Out-Null
powercfg /change standby-timeout-dc 0 | Out-Null
powercfg /change hibernate-timeout-ac 0 | Out-Null
powercfg /change hibernate-timeout-dc 0 | Out-Null
powercfg /change disk-timeout-ac 0 | Out-Null
powercfg /change monitor-timeout-ac 0 | Out-Null
# 合盖动作 0 = 不采取任何操作（AC / 电池）
powercfg /setacvalueindex SCHEME_CURRENT 4f971e89-eebd-4455-a8de-9e59040e7347 5ca83367-6e45-459f-a27b-476b1d01c936 0 | Out-Null
powercfg /setdcvalueindex SCHEME_CURRENT 4f971e89-eebd-4455-a8de-9e59040e7347 5ca83367-6e45-459f-a27b-476b1d01c936 0 | Out-Null
# 无线适配器省电模式 0 = 最高性能
powercfg /setacvalueindex SCHEME_CURRENT 19cbb8fa-5279-450e-9fac-8a3d5fedd0c1 12bbebe6-58d6-4636-95bb-3217ef867c1a 0 | Out-Null
powercfg /setactive SCHEME_CURRENT | Out-Null
Write-Host '    完成'

Write-Step '结果'
$os = Get-CimInstance Win32_OperatingSystem
$ips = Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' } |
    Select-Object IPAddress, InterfaceAlias
$ips | ForEach-Object { Write-Host ("    {0}  ({1})" -f $_.IPAddress, $_.InterfaceAlias) }

Write-Host ''
Write-Host '================= 请把下面三行发给开发机 =================' -ForegroundColor Green
Write-Host "账号：$DeployUser"
Write-Host "IP：$((($ips | Select-Object -ExpandProperty IPAddress) -join ' / '))"
Write-Host "系统：$($os.Caption) build $($os.BuildNumber)"
Write-Host '==========================================================' -ForegroundColor Green
Write-Host ''
Write-Host '提示：如果开发机连不上，先确认两台机器在同一个 Wi-Fi，' -ForegroundColor Yellow
Write-Host '      并且路由器没有开启“AP 隔离 / 访客网络”。' -ForegroundColor Yellow
