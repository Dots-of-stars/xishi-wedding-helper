[CmdletBinding()]
param(
    [switch]$KeepContainer
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $projectRoot

function Resolve-DockerPath {
    $command = Get-Command docker -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }

    $candidates = @(
        (Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\resources\bin\docker.exe'),
        'C:\Program Files\Docker\Docker\resources\bin\docker.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path -LiteralPath $candidate -PathType Leaf) {
            return $candidate
        }
    }
    throw '未找到 Docker。请先安装并启动 Docker Desktop。'
}

function Invoke-Docker {
    & $script:dockerPath @args
    if ($LASTEXITCODE -ne 0) {
        throw "Docker 命令执行失败：docker $($args -join ' ')"
    }
}

$dockerPath = Resolve-DockerPath
& $dockerPath info *> $null
if ($LASTEXITCODE -ne 0) {
    $desktop = Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\Docker Desktop.exe'
    if (Test-Path -LiteralPath $desktop -PathType Leaf) {
        Start-Process -FilePath $desktop -WindowStyle Hidden
    }
    for ($attempt = 0; $attempt -lt 20; $attempt++) {
        Start-Sleep -Seconds 3
        & $dockerPath info *> $null
        if ($LASTEXITCODE -eq 0) {
            break
        }
    }
}
& $dockerPath info *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Desktop 未能启动。'
}

$mavenCommand = Get-Command mvn -ErrorAction SilentlyContinue
$useMavenWrapper = -not $mavenCommand
if ($useMavenWrapper -and -not (Test-Path -LiteralPath (Join-Path $projectRoot 'mvnw.cmd'))) {
    throw '未找到 Maven 或项目 Maven Wrapper。'
}

$suffix = [Guid]::NewGuid().ToString('N').Substring(0, 10)
$containerName = "wedding-migration-$suffix"
$databaseName = 'wedding_migration_test'
$rootPassword = "MigrationRoot_$suffix"

$previousEnvironment = @{
    RUN_MYSQL_MIGRATION_TEST = $env:RUN_MYSQL_MIGRATION_TEST
    MYSQL_MIGRATION_JDBC_URL = $env:MYSQL_MIGRATION_JDBC_URL
    MYSQL_MIGRATION_USERNAME = $env:MYSQL_MIGRATION_USERNAME
    MYSQL_MIGRATION_PASSWORD = $env:MYSQL_MIGRATION_PASSWORD
}

try {
    Write-Host "启动临时 MySQL 8 容器：$containerName"
    Invoke-Docker run -d `
        --name $containerName `
        -e "MYSQL_ROOT_PASSWORD=$rootPassword" `
        -e "MYSQL_DATABASE=$databaseName" `
        -p '127.0.0.1::3306' `
        mysql:8.0 `
        --character-set-server=utf8mb4 `
        --collation-server=utf8mb4_unicode_ci `
        --default-time-zone=+08:00 | Out-Null

    $databaseReady = $false
    for ($attempt = 0; $attempt -lt 40; $attempt++) {
        & $dockerPath exec `
            -e "MYSQL_PWD=$rootPassword" `
            $containerName `
            mysqladmin ping -h 127.0.0.1 -uroot --silent 2>$null
        if ($LASTEXITCODE -eq 0) {
            $databaseReady = $true
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not $databaseReady) {
        & $dockerPath logs --tail 60 $containerName
        throw '临时 MySQL 未能按时就绪。'
    }

    $portMapping = & $dockerPath port $containerName 3306/tcp |
        Select-Object -First 1
    if (-not $portMapping -or $portMapping -notmatch ':(\d+)$') {
        throw "无法识别临时 MySQL 端口：$portMapping"
    }
    $hostPort = $Matches[1]

    $env:RUN_MYSQL_MIGRATION_TEST = 'true'
    $env:MYSQL_MIGRATION_JDBC_URL = (
        "jdbc:mysql://127.0.0.1:$hostPort/$databaseName" +
        '?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true' +
        '&characterEncoding=UTF-8&useUnicode=true'
    )
    $env:MYSQL_MIGRATION_USERNAME = 'root'
    $env:MYSQL_MIGRATION_PASSWORD = $rootPassword

    Write-Host '在真实 MySQL 8 上执行 Flyway 迁移验证...'
    if ($useMavenWrapper) {
        & (Join-Path $projectRoot 'mvnw.cmd') -q -Dtest=MySqlMigrationVerificationTest test
    } else {
        & $mavenCommand.Source -q -Dtest=MySqlMigrationVerificationTest test
    }
    if ($LASTEXITCODE -ne 0) {
        throw 'MySQL 迁移验证失败。'
    }

    Write-Host 'MySQL 迁移验证通过：19 个脚本已应用，当前版本 V20。'
} finally {
    foreach ($key in $previousEnvironment.Keys) {
        [Environment]::SetEnvironmentVariable($key, $previousEnvironment[$key], 'Process')
    }

    $containerStillExists = & $dockerPath ps -a --filter "name=^/${containerName}$" --format '{{.Names}}'
    if ($KeepContainer -and $containerStillExists) {
        Write-Host "已保留临时容器：$containerName"
    } elseif ($containerStillExists) {
        & $dockerPath rm -f $containerName *> $null
    }
}
