param(
    [Parameter(Mandatory = $true)]
    [string]$RepositoryUrl
)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

function Run-Git {
    param([string[]]$GitArgs)
    & git @GitArgs
    if ($LASTEXITCODE -ne 0) { throw 'Git завершился с ошибкой.' }
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { throw 'Установите Git for Windows.' }
if (-not (Test-Path -LiteralPath '.git')) { Run-Git -GitArgs @('init', '-b', 'main') }

& git config user.name *> $null
if ($LASTEXITCODE -ne 0) { throw 'Настройте имя: git config --global user.name "Ваше имя"' }
& git config user.email *> $null
if ($LASTEXITCODE -ne 0) { throw 'Настройте email: git config --global user.email "you@example.com"' }

Run-Git -GitArgs @('add', '-A')
& git diff --cached --quiet
if ($LASTEXITCODE -eq 1) { Run-Git -GitArgs @('commit', '-m', 'Add Healthy Posture Android app') }
elseif ($LASTEXITCODE -ne 0) { throw 'Не удалось проверить изменения Git.' }

& git remote get-url origin *> $null
if ($LASTEXITCODE -eq 0) { Run-Git -GitArgs @('remote', 'set-url', 'origin', $RepositoryUrl) }
else { Run-Git -GitArgs @('remote', 'add', 'origin', $RepositoryUrl) }

Run-Git -GitArgs @('branch', '-M', 'main')
Run-Git -GitArgs @('push', '-u', 'origin', 'main')
Write-Host 'Проект отправлен. Откройте вкладку Actions в репозитории GitHub.'
