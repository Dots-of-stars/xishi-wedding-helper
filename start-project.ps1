[CmdletBinding()]
param(
    [int]$Port = 8080,
    [switch]$RemoteDebug
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

$docker = Get-Command docker -ErrorAction SilentlyContinue
if (-not $docker) {
    $candidate = 'C:\Users\abc\AppData\Local\Programs\DockerDesktop\resources\bin\docker.exe'
    if (Test-Path -LiteralPath $candidate) {
        $dockerPath = $candidate
    } else {
        throw '未找到 Docker，请先安装并启动 Docker Desktop。'
    }
} else {
    $dockerPath = $docker.Source
}

function Invoke-Docker {
    & $dockerPath @args
    if ($LASTEXITCODE -ne 0) {
        throw "Docker 命令执行失败：docker $($args -join ' ')"
    }
}

function Get-ContainerEnvironment([string]$containerName, [string]$key) {
    $exists = & $dockerPath ps -a --filter "name=^/${containerName}$" --format '{{.Names}}'
    if (-not $exists) {
        return $null
    }
    $line = & $dockerPath inspect $containerName --format '{{range .Config.Env}}{{println .}}{{end}}' |
        Where-Object { $_ -like "$key=*" } |
        Select-Object -First 1
    if (-not $line) {
        return $null
    }
    return $line.Substring($key.Length + 1)
}

function Get-DotEnvValue([string]$key) {
    $envFile = Join-Path $projectRoot '.env'
    if (-not (Test-Path -LiteralPath $envFile)) {
        return $null
    }
    $line = Get-Content -LiteralPath $envFile |
        Where-Object { $_ -match "^\s*$([regex]::Escape($key))\s*=" } |
        Select-Object -Last 1
    if (-not $line) {
        return $null
    }
    return (($line -split '=', 2)[1]).Trim()
}

$dockerReady = $false
try {
    & $dockerPath info *> $null
    $dockerReady = $LASTEXITCODE -eq 0
} catch {
    $dockerReady = $false
}

if (-not $dockerReady) {
    $desktop = 'C:\Users\abc\AppData\Local\Programs\DockerDesktop\Docker Desktop.exe'
    if (Test-Path -LiteralPath $desktop) {
        Start-Process -FilePath $desktop -WindowStyle Hidden
    }
    for ($i = 0; $i -lt 24; $i++) {
        Start-Sleep -Seconds 5
        try {
            & $dockerPath info *> $null
            $dockerReady = $LASTEXITCODE -eq 0
        } catch {
            $dockerReady = $false
        }
        if ($dockerReady) {
            break
        }
    }
    if (-not $dockerReady) {
        throw 'Docker Desktop 未能启动。'
    }
}

$dbContainer = 'wedding-helper-db-1'
$dbExists = & $dockerPath ps -a --filter "name=^/${dbContainer}$" --format '{{.Names}}'
if (-not $dbExists) {
    throw "未找到现有数据库容器 $dbContainer。请先恢复数据库或使用 docker compose 初始化数据库。"
}

Invoke-Docker start $dbContainer | Out-Null
$networkName = (& $dockerPath inspect $dbContainer | ConvertFrom-Json).NetworkSettings.Networks.PSObject.Properties.Name |
    Select-Object -First 1
if (-not $networkName) {
    throw '无法识别现有数据库的 Docker 网络。'
}

$dbUrl = Get-DotEnvValue 'DB_URL'
if (-not $dbUrl) {
    $dbUrl = Get-ContainerEnvironment 'wedding-helper-app-1' 'DB_URL'
}
if (-not $dbUrl) {
    $dbUrl = "jdbc:mysql://${dbContainer}:3306/wedding_db?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&characterEncoding=UTF-8&useUnicode=true"
}

$dbUser = Get-DotEnvValue 'DB_USERNAME'
if (-not $dbUser) {
    $dbUser = Get-ContainerEnvironment 'wedding-helper-app-1' 'DB_USERNAME'
}
if (-not $dbUser) {
    $dbUser = 'root'
}

$dbPassword = Get-DotEnvValue 'DB_PASSWORD'
if (-not $dbPassword) {
    $dbPassword = Get-ContainerEnvironment 'wedding-helper-app-1' 'DB_PASSWORD'
}
if (-not $dbPassword) {
    throw '无法读取数据库密码，请在本机 .env 中设置 DB_PASSWORD。'
}

$jwtSecret = Get-DotEnvValue 'JWT_SECRET'
if (-not $jwtSecret) {
    $jwtSecret = Get-ContainerEnvironment 'wedding-helper-app-1' 'JWT_SECRET'
}
if (-not $jwtSecret) {
    $runtimeDirectory = Join-Path $projectRoot '.runtime'
    $jwtSecretFile = Join-Path $runtimeDirectory 'jwt-secret.txt'
    if (Test-Path -LiteralPath $jwtSecretFile) {
        $jwtSecret = (Get-Content -LiteralPath $jwtSecretFile -Raw).Trim()
    } else {
        New-Item -ItemType Directory -Path $runtimeDirectory -Force | Out-Null
        $bytes = New-Object byte[] 48
        [System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
        $jwtSecret = [Convert]::ToBase64String($bytes)
        [System.IO.File]::WriteAllText($jwtSecretFile, $jwtSecret)
    }
}

$initialMemberPassword = Get-DotEnvValue 'INITIAL_MEMBER_PASSWORD'

$deepSeekKey = $env:DEEPSEEK_API_KEY
if (-not $deepSeekKey) {
    $deepSeekKey = Get-ContainerEnvironment 'wedding-helper-app-1' 'DEEPSEEK_API_KEY'
}

$lanAddress = Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object {
        $_.IPAddress -notlike '127.*' -and
        $_.IPAddress -notlike '169.254.*' -and
        $_.InterfaceAlias -notmatch 'Loopback|vEthernet|WSL|Hyper-V'
    } |
    Sort-Object @{ Expression = { if ($_.InterfaceAlias -eq 'WLAN') { 0 } else { 1 } } } |
    Select-Object -First 1 -ExpandProperty IPAddress

$corsOrigins = "http://localhost:$Port,http://127.0.0.1:$Port,http://localhost:5173,http://127.0.0.1:5173"
if ($lanAddress) {
    $corsOrigins = "$corsOrigins,http://${lanAddress}:$Port"
}

# Windows 会锁定正在被容器挂载的 JAR。必须先移除 API 容器，
# 否则 Maven 无法覆盖 target 中的同名文件。
& $dockerPath rm -f wedding-helper-web wedding-helper-api *> $null

$targetDirectory = [System.IO.Path]::GetFullPath((Join-Path $projectRoot 'target'))
$jarOutputPath = [System.IO.Path]::GetFullPath(
    (Join-Path $targetDirectory 'helper-0.0.1-SNAPSHOT.jar'))
if (-not $jarOutputPath.StartsWith(
        $targetDirectory + [System.IO.Path]::DirectorySeparatorChar,
        [System.StringComparison]::OrdinalIgnoreCase)) {
    throw 'JAR 路径超出 target 目录，拒绝继续。'
}
if (Test-Path -LiteralPath $jarOutputPath -PathType Container) {
    Remove-Item -LiteralPath $jarOutputPath -Recurse -Force
}

Write-Host '1/5 构建最新后端...'
& (Join-Path $projectRoot 'mvnw.cmd') -q clean -DskipTests package
if ($LASTEXITCODE -ne 0) {
    throw '后端构建失败。'
}
$jar = (Resolve-Path (Join-Path $projectRoot 'target/helper-0.0.1-SNAPSHOT.jar')).Path

Write-Host '2/5 构建独立前端镜像...'
try {
    Invoke-Docker build -t xishi-wedding-web:local (Join-Path $projectRoot 'frontend') | Out-Host
} catch {
    & $dockerPath image inspect xishi-wedding-web:local *> $null
    if ($LASTEXITCODE -ne 0) {
        throw
    }
    Write-Warning 'Docker 镜像仓库不可用，复用本地已构建的前端镜像。'
}

Write-Host '3/5 替换旧应用容器...'
& $dockerPath stop wedding-helper-app-1 *> $null

$debugPortArguments = @()
$debugJvmArguments = @()
$initialPasswordArguments = @()
if ($RemoteDebug) {
    $debugPortArguments = @('-p', '127.0.0.1:5005:5005')
    $debugJvmArguments = @(
        '-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005'
    )
}
if ($initialMemberPassword) {
    $initialPasswordArguments = @('-e', "INITIAL_MEMBER_PASSWORD=$initialMemberPassword")
}

Write-Host '4/5 启动 API 和前端网关...'
Invoke-Docker run -d `
    --name wedding-helper-api `
    --restart unless-stopped `
    --network $networkName `
    --network-alias app `
    @debugPortArguments `
    @initialPasswordArguments `
    --entrypoint java `
    -e "DB_URL=$dbUrl" `
    -e "DB_USERNAME=$dbUser" `
    -e "DB_PASSWORD=$dbPassword" `
    -e "JWT_SECRET=$jwtSecret" `
    -e 'JWT_REFRESH_COOKIE_SECURE=false' `
    -e 'SPRING_PROFILES_ACTIVE=prod' `
    -e "DEEPSEEK_API_KEY=$deepSeekKey" `
    -e "CORS_ALLOWED_ORIGINS=$corsOrigins" `
    -e 'SMS_DEV_MODE=true' `
    -e 'RATE_LIMIT_TRUST_FORWARDED_HEADERS=true' `
    -e 'TZ=Asia/Shanghai' `
    -v "${jar}:/app/app.jar:ro" `
    eclipse-temurin:17-jre-jammy `
    @debugJvmArguments `
    '-XX:MaxRAMPercentage=75.0' `
    '-Duser.timezone=Asia/Shanghai' `
    -jar /app/app.jar | Out-Null

Invoke-Docker run -d `
    --name wedding-helper-web `
    --restart unless-stopped `
    --network $networkName `
    -p "0.0.0.0:${Port}:80" `
    xishi-wedding-web:local | Out-Null

Write-Host '5/5 等待服务就绪...'
$ready = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $health = Invoke-RestMethod -Uri "http://127.0.0.1:$Port/api/health" -TimeoutSec 3
        if ($health.code -eq 200) {
            $ready = $true
            break
        }
    } catch {
        Start-Sleep -Seconds 2
    }
}

if (-not $ready) {
    & $dockerPath logs --tail=80 wedding-helper-api
    & $dockerPath logs --tail=80 wedding-helper-web
    throw '服务启动超时。'
}

$firewallRuleName = "囍事帮手机访问 $Port"
$firewallRule = Get-NetFirewallRule -DisplayName $firewallRuleName -ErrorAction SilentlyContinue
if (-not $firewallRule) {
    $firewallCommand = "New-NetFirewallRule -DisplayName '$firewallRuleName' -Direction Inbound -Protocol TCP -LocalPort $Port -Action Allow -Profile Any | Out-Null"
    try {
        Start-Process -FilePath 'powershell.exe' -Verb RunAs -WindowStyle Hidden `
            -ArgumentList '-NoProfile', '-Command', $firewallCommand
    } catch {
        Write-Host "手机无法访问时，请以管理员身份开放 TCP $Port 端口。" -ForegroundColor Yellow
    }
}

Write-Host ''
Write-Host '囍事帮已以分离架构启动。' -ForegroundColor Green
Write-Host "电脑访问：http://localhost:$Port"
if ($lanAddress) {
    Write-Host "手机访问：http://${lanAddress}:$Port" -ForegroundColor Yellow
}
if ($RemoteDebug) {
    Write-Host 'IDEA Remote JVM Debug：localhost:5005' -ForegroundColor Cyan
}
Write-Host '停止服务：powershell -ExecutionPolicy Bypass -File .\stop-project.ps1'
