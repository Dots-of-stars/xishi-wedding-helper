$ErrorActionPreference = 'Stop'
$docker = Get-Command docker -ErrorAction SilentlyContinue
if (-not $docker) {
    $dockerPath = 'C:\Users\abc\AppData\Local\Programs\DockerDesktop\resources\bin\docker.exe'
} else {
    $dockerPath = $docker.Source
}

& $dockerPath rm -f wedding-helper-web wedding-helper-api *> $null
Write-Host '前端和 API 容器已停止，MySQL 数据卷未删除。'
