[CmdletBinding()]
param(
    [string]$ContainerName = 'wedding-helper-db-1',
    [string]$OutputDirectory = ''
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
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
    throw '未找到 Docker。'
}

function Get-ContainerEnvironmentValue([string]$key) {
    $line = & $script:docker inspect $ContainerName --format '{{range .Config.Env}}{{println .}}{{end}}' |
        Where-Object { $_ -like "$key=*" } |
        Select-Object -First 1
    if (-not $line) {
        return $null
    }
    return $line.Substring($key.Length + 1)
}

$docker = Resolve-DockerPath
& $docker info *> $null
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Desktop 未运行。'
}

$running = & $docker ps --filter "name=^/${ContainerName}$" --format '{{.Names}}'
if ($running -ne $ContainerName) {
    throw "数据库容器未运行：$ContainerName"
}
$databaseName = Get-ContainerEnvironmentValue 'MYSQL_DATABASE'
$databaseUser = Get-ContainerEnvironmentValue 'MYSQL_USER'
if (-not $databaseUser) {
    $databaseUser = 'root'
}
$databasePassword = Get-ContainerEnvironmentValue 'MYSQL_PASSWORD'
if (-not $databasePassword) {
    $databasePassword = Get-ContainerEnvironmentValue 'MYSQL_ROOT_PASSWORD'
}
if (-not $databaseName -or -not $databasePassword) {
    throw '无法从数据库容器读取备份配置。'
}
if ($databaseName -notmatch '^[A-Za-z0-9_]+$' -or $databaseUser -notmatch '^[A-Za-z0-9_]+$') {
    throw '数据库名称或用户名格式异常，拒绝备份。'
}

if (-not $OutputDirectory) {
    $OutputDirectory = Join-Path $projectRoot 'backups'
}
New-Item -ItemType Directory -Path $OutputDirectory -Force | Out-Null
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$temporaryContainerFile = "/tmp/wedding-backup-$timestamp.sql"
$sqlFile = Join-Path $OutputDirectory "wedding-$timestamp.sql"
$zipFile = "$sqlFile.zip"

try {
    $dumpCommand = (
        'mysqldump --single-transaction --routines --triggers ' +
        '--set-gtid-purged=OFF ' +
        "-u$databaseUser `"$databaseName`" " +
        "> $temporaryContainerFile"
    )
    & $docker exec -e "MYSQL_PWD=$databasePassword" $ContainerName sh -c $dumpCommand
    if ($LASTEXITCODE -ne 0) {
        throw 'mysqldump 执行失败。'
    }
    & $docker cp "${ContainerName}:$temporaryContainerFile" $sqlFile | Out-Null
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $sqlFile)) {
        throw '无法复制备份文件。'
    }
    if ((Get-Item -LiteralPath $sqlFile).Length -le 0) {
        throw '备份文件为空。'
    }
    Compress-Archive -LiteralPath $sqlFile -DestinationPath $zipFile -Force
    Write-Host "备份完成：$zipFile"
    Write-Output $zipFile
} finally {
    & $docker exec $ContainerName rm -f $temporaryContainerFile *> $null
    if (Test-Path -LiteralPath $sqlFile) {
        Remove-Item -LiteralPath $sqlFile -Force
    }
}
