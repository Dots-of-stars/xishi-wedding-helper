[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$BackupFile,
    [switch]$ConfirmRestore,
    [string]$TargetDatabase = '',
    [switch]$CreateDatabase,
    [string]$ContainerName = 'wedding-helper-db-1'
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
Set-Location $projectRoot

if (-not $ConfirmRestore) {
    throw '恢复会写入数据库。确认目标后重新执行并增加 -ConfirmRestore。'
}
if (-not (Test-Path -LiteralPath $BackupFile -PathType Leaf)) {
    throw "备份文件不存在：$BackupFile"
}

function Resolve-DockerPath {
    $command = Get-Command docker -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }
    $candidate = Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\resources\bin\docker.exe'
    if (Test-Path -LiteralPath $candidate -PathType Leaf) {
        return $candidate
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
$running = & $docker ps --filter "name=^/${ContainerName}$" --format '{{.Names}}'
if ($running -ne $ContainerName) {
    throw "数据库容器未运行：$ContainerName"
}

if (-not $TargetDatabase) {
    $TargetDatabase = Get-ContainerEnvironmentValue 'MYSQL_DATABASE'
}
if ($TargetDatabase -notmatch '^[A-Za-z0-9_]+$') {
    throw "数据库名称不合法：$TargetDatabase"
}
$databaseUser = Get-ContainerEnvironmentValue 'MYSQL_USER'
if (-not $databaseUser) {
    $databaseUser = 'root'
}
$databasePassword = Get-ContainerEnvironmentValue 'MYSQL_PASSWORD'
if (-not $databasePassword) {
    $databasePassword = Get-ContainerEnvironmentValue 'MYSQL_ROOT_PASSWORD'
}
if (-not $databasePassword -or $databaseUser -notmatch '^[A-Za-z0-9_]+$') {
    throw '无法从数据库容器读取恢复凭据。'
}

$resolvedBackup = (Resolve-Path -LiteralPath $BackupFile).Path
$temporaryDirectory = Join-Path $env:TEMP ("wedding-restore-" + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $temporaryDirectory | Out-Null
$containerFile = "/tmp/wedding-restore-$([Guid]::NewGuid().ToString('N')).sql"

try {
    $sqlFile = $resolvedBackup
    if ([System.IO.Path]::GetExtension($resolvedBackup) -eq '.zip') {
        Expand-Archive -LiteralPath $resolvedBackup -DestinationPath $temporaryDirectory -Force
        $sqlFile = Get-ChildItem -LiteralPath $temporaryDirectory -Filter '*.sql' -File |
            Select-Object -First 1 -ExpandProperty FullName
    }
    if (-not $sqlFile -or -not (Test-Path -LiteralPath $sqlFile -PathType Leaf)) {
        throw '压缩包中未找到 SQL 文件。'
    }

    if ($CreateDatabase) {
        $createDatabaseCommand = (
            "mysql -u$databaseUser -e 'CREATE DATABASE IF NOT EXISTS $TargetDatabase " +
            "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;'"
        )
        & $docker exec -e "MYSQL_PWD=$databasePassword" $ContainerName sh -c $createDatabaseCommand
        if ($LASTEXITCODE -ne 0) {
            throw '目标数据库创建失败。'
        }
    }

    & $docker cp $sqlFile "${ContainerName}:$containerFile" | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw '无法复制恢复文件到容器。'
    }
    $restoreCommand = (
        "mysql -u$databaseUser " +
        "`"$TargetDatabase`" < $containerFile"
    )
    & $docker exec -e "MYSQL_PWD=$databasePassword" $ContainerName sh -c $restoreCommand
    if ($LASTEXITCODE -ne 0) {
        throw 'mysql 恢复失败。'
    }
    Write-Host "恢复完成：$TargetDatabase"
} finally {
    & $docker exec $ContainerName rm -f $containerFile *> $null
    if (Test-Path -LiteralPath $temporaryDirectory) {
        Remove-Item -LiteralPath $temporaryDirectory -Recurse -Force
    }
}
