#Requires -RunAsAdministrator
<#
.SYNOPSIS
    修复版：确保 SSH 公钥和 sshd 可用，再尝试创建 deploy 账号。
    原脚本在“创建 deploy”处退出，导致公钥没写、SSH 还没通。

.DESCRIPTION
    - 先写公钥（当前管理员账号 + deploy 账号两条路都覆盖）
    - 再尝试建 deploy；失败只提示，不中断
    - 全程写日志：%TEMP%\watercraft-ssh-setup.log

    在管理员 PowerShell 里执行：
        powershell -ExecutionPolicy Bypass -File .\enable-ssh-fix.ps1
#>

$ErrorActionPreference = 'Stop'

# 关键：Get-LocalUser / Get-LocalGroup 只在 Windows PowerShell 5.1 里可靠。
# 如果用户是在 PowerShell 7（pwsh）里运行，自动切回 5.1 再执行一遍。
if ($PSVersionTable.PSEdition -eq 'Core') {
    Write-Host '检测到 PowerShell 7，切换到 Windows PowerShell 5.1 执行...' -ForegroundColor Yellow
    & "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe" -NoProfile -ExecutionPolicy Bypass -File $PSCommandPath
    exit $LASTEXITCODE
}

$PubKey     = 'ssh-ed25519 AAAAC3NzaC1lZDI1NTE5AAAAIBhTFL0VnkjU7KqJDn2g3WO+nnQPWgufKUepnJmQM5w+ watercraft-deploy'
$DeployUser = 'deploy'
$logPath    = Join-Path $env:TEMP 'watercraft-ssh-setup.log'

$transcript = $false
try { Start-Transcript -Path $logPath -Append | Out-Null; $transcript = $true } catch { }

function Step($t) { Write-Host "`n==> $t" -ForegroundColor Cyan }

try {
    Step '1/6 确认 OpenSSH Server'
    $cap = Get-WindowsCapability -Online | Where-Object { $_.Name -like 'OpenSSH.Server*' } | Select-Object -First 1
    if (-not $cap) { throw '找不到 OpenSSH.Server 可选功能。' }
    if ($cap.State -ne 'Installed') { Add-WindowsCapability -Online -Name $cap.Name | Out-Null }
    Set-Service -Name sshd -StartupType Automatic
    Start-Service -Name sshd
    Write-Host "    sshd 状态：$((Get-Service sshd).Status)"

    Step '2/6 放行防火墙 22'
    try {
        # 不能用 OpenSSH-Server-In-TCP：装 OpenSSH 时系统已经建了同名规则，
        # New-NetFirewallRule 会直接报 ERROR_ALREADY_EXISTS。
        $fwRule = 'watercraft-ssh-22'
        if (-not (Get-NetFirewallRule -Name $fwRule -ErrorAction SilentlyContinue)) {
            New-NetFirewallRule -Name $fwRule -DisplayName 'watercraft SSH 22' `
                -Enabled True -Direction Inbound -Protocol TCP -Action Allow -LocalPort 22 | Out-Null
        }
        # 顺手把系统自带的 OpenSSH 规则也启用
        Get-NetFirewallRule -Name 'OpenSSH-Server-In-TCP' -ErrorAction SilentlyContinue |
            Enable-NetFirewallRule -ErrorAction SilentlyContinue
        Write-Host '    已放行'
    }
    catch {
        Write-Host "    [警告] 防火墙规则创建失败：$($_.Exception.Message)" -ForegroundColor Yellow
        Write-Host '    → 继续往下走，公钥优先。' -ForegroundColor Yellow
    }

    Step '3/6 写公钥（关键步骤）'
    $sshDir = Join-Path $env:ProgramData 'ssh'
    New-Item -ItemType Directory -Force -Path $sshDir | Out-Null
    $adminKeyFile = Join-Path $sshDir 'administrators_authorized_keys'
    if (-not (Test-Path $adminKeyFile)) { New-Item -ItemType File -Path $adminKeyFile | Out-Null }
    $existing = Get-Content $adminKeyFile -ErrorAction SilentlyContinue
    if ($existing -notcontains $PubKey) {
        [System.IO.File]::AppendAllText($adminKeyFile, $PubKey + "`n", [System.Text.Encoding]::ASCII)
    }
    icacls.exe $adminKeyFile /inheritance:r /grant:r '*S-1-5-32-544:F' /grant:r '*S-1-5-18:F' | Out-Null
    Write-Host "    已写入 $adminKeyFile"

    # 当前账号如果不是管理员，走用户级 authorized_keys；是管理员则上面那份生效
    $userKeyDir = Join-Path $env:USERPROFILE '.ssh'
    New-Item -ItemType Directory -Force -Path $userKeyDir | Out-Null
    $userKeyFile = Join-Path $userKeyDir 'authorized_keys'
    if (-not (Test-Path $userKeyFile)) { New-Item -ItemType File -Path $userKeyFile | Out-Null }
    $userExisting = Get-Content $userKeyFile -ErrorAction SilentlyContinue
    if ($userExisting -notcontains $PubKey) {
        [System.IO.File]::AppendAllText($userKeyFile, $PubKey + "`n", [System.Text.Encoding]::ASCII)
    }
    Write-Host "    已写入 $userKeyFile"

    Step '4/6 电源设置：不睡眠、合盖不动作'
    powercfg /change standby-timeout-ac 0 | Out-Null
    powercfg /change standby-timeout-dc 0 | Out-Null
    powercfg /change hibernate-timeout-ac 0 | Out-Null
    powercfg /change hibernate-timeout-dc 0 | Out-Null
    powercfg /change disk-timeout-ac 0 | Out-Null
    powercfg /change monitor-timeout-ac 0 | Out-Null
    powercfg /setacvalueindex SCHEME_CURRENT 4f971e89-eebd-4455-a8de-9e59040e7347 5ca83367-6e45-459f-a27b-476b1d01c936 0 | Out-Null
    powercfg /setdcvalueindex SCHEME_CURRENT 4f971e89-eebd-4455-a8de-9e59040e7347 5ca83367-6e45-459f-a27b-476b1d01c936 0 | Out-Null
    powercfg /setacvalueindex SCHEME_CURRENT 19cbb8fa-5279-450e-9fac-8a3d5fedd0c1 12bbebe6-58d6-4636-95bb-3217ef867c1a 0 | Out-Null
    powercfg /setactive SCHEME_CURRENT | Out-Null
    Write-Host '    完成'

    Step '5/6 尝试创建 deploy（失败不影响 SSH）'
    $deployReady = $false
    try {
        $u = Get-LocalUser -Name $DeployUser -ErrorAction SilentlyContinue
        if (-not $u) {
            $bytes = New-Object byte[] 18
            $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
            try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
            # 大小写 + 数字 + 符号，确保满足 Windows 默认复杂性策略
            $plain = 'Wc-' + [Convert]::ToBase64String($bytes).TrimEnd('=') + '!9'
            New-LocalUser -Name $DeployUser -Password (ConvertTo-SecureString $plain -AsPlainText -Force) `
                -PasswordNeverExpires -AccountNeverExpires -Description 'watercraft 部署账号' | Out-Null
            Add-LocalGroupMember -Group (Get-LocalGroup -SID 'S-1-5-32-544') -Member $DeployUser
            Write-Host "    已创建 deploy，密码（请抄下）：$plain" -ForegroundColor Yellow
        }
        else {
            if (-not $u.Enabled) { Enable-LocalUser -Name $DeployUser }
            $members = Get-LocalGroupMember -Group (Get-LocalGroup -SID 'S-1-5-32-544') -ErrorAction SilentlyContinue
            if (-not ($members | Where-Object { $_.Name -like "*\$DeployUser" })) {
                Add-LocalGroupMember -Group (Get-LocalGroup -SID 'S-1-5-32-544') -Member $DeployUser
                Write-Host '    已存在，补加入 Administrators'
            }
            else { Write-Host '    已存在且已是管理员' }
        }
        $deployReady = $true
    }
    catch {
        Write-Host "    [失败] $($_.Exception.Message)" -ForegroundColor Red
        Write-Host '    → 不影响 SSH：公钥对现有管理员账号同样生效。' -ForegroundColor Yellow
    }

    Step '6/6 重启 sshd 并输出信息'
    Restart-Service -Name sshd
    Start-Sleep -Seconds 1

    $os = Get-CimInstance Win32_OperatingSystem
    $ips = Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '169.254.*' }
    $sshUser = if ($deployReady) { $DeployUser } else { $env:USERNAME }

    Write-Host ''
    Write-Host "    当前登录账号：$env:USERNAME"
    $ips | ForEach-Object { Write-Host "    IP：$($_.IPAddress)  ($($_.InterfaceAlias))" }
    Write-Host "    系统：$($os.Caption) build $($os.BuildNumber)"
    Write-Host ''
    Write-Host '================= 请把下面三行发回开发机 =================' -ForegroundColor Green
    Write-Host "SSH 用户：$sshUser"
    Write-Host "IP：$((($ips | Select-Object -ExpandProperty IPAddress) -join ' / '))"
    Write-Host "系统：$($os.Caption) build $($os.BuildNumber)"
    Write-Host '==========================================================' -ForegroundColor Green
    Write-Host ''
    Write-Host "完整日志：$logPath" -ForegroundColor Cyan
}
catch {
    Write-Host "`n[脚本出错] $($_.Exception.Message)" -ForegroundColor Red
    Write-Host "完整日志：$logPath" -ForegroundColor Cyan
    throw
}
finally {
    if ($transcript) { try { Stop-Transcript | Out-Null } catch { } }
}
