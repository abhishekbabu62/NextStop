$ErrorActionPreference = 'Stop'
$projectRoot = $PSScriptRoot
$jarPath = Join-Path $projectRoot 'target\nextstop-1.0.0.jar'
$databaseFile = Join-Path $projectRoot 'data\nextstop.mv.db'
$appUrl = 'http://127.0.0.1:8080/'

Set-Location -LiteralPath $projectRoot
New-Item -ItemType Directory -Path (Join-Path $projectRoot 'data') -Force | Out-Null

try {
    $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/actuator/health' -TimeoutSec 2
    if ($health.status -eq 'UP') {
        Write-Host 'NextStop is already running. Opening the full-stack app.' -ForegroundColor Green
        Start-Process $appUrl
        exit 0
    }
} catch { }

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Write-Host 'Java was not found. Install JDK 21 or newer and restart this window.' -ForegroundColor Red
    exit 1
}
if (-not (Test-Path -LiteralPath $jarPath)) {
    Write-Host 'The packaged app is missing: target\nextstop-1.0.0.jar' -ForegroundColor Red
    exit 1
}

if (-not (Test-Path -LiteralPath $databaseFile)) {
    Write-Host 'First launch: create the initial administrator account.' -ForegroundColor Cyan
    $adminUsername = Read-Host 'Admin username (press Enter for admin)'
    if ([string]::IsNullOrWhiteSpace($adminUsername)) { $adminUsername = 'admin' }
    if ($adminUsername -notmatch '^[A-Za-z0-9_.-]{3,40}$') {
        Write-Host 'Username must be 3–40 letters, numbers, dots, underscores, or hyphens.' -ForegroundColor Red
        exit 1
    }
    $adminEmail = Read-Host 'Admin email address'
    if ($adminEmail -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$') {
        Write-Host 'Enter a valid email address.' -ForegroundColor Red
        exit 1
    }
    do {
        $securePassword = Read-Host 'Admin password (at least 16 characters; input is hidden)' -AsSecureString
        $password = [Net.NetworkCredential]::new('', $securePassword).Password
        if ($password.Length -lt 16 -or [Text.Encoding]::UTF8.GetByteCount($password) -gt 72) {
            Write-Host 'Password must be at least 16 characters and no more than 72 UTF-8 bytes.' -ForegroundColor Yellow
            continue
        }
        $secureConfirm = Read-Host 'Confirm admin password' -AsSecureString
        $confirm = [Net.NetworkCredential]::new('', $secureConfirm).Password
        if ($password -cne $confirm) { Write-Host 'Passwords did not match; try again.' -ForegroundColor Yellow }
    } while ($password.Length -lt 16 -or [Text.Encoding]::UTF8.GetByteCount($password) -gt 72 -or $password -cne $confirm)

    $env:INITIAL_ADMIN_USERNAME = $adminUsername
    $env:INITIAL_ADMIN_EMAIL = $adminEmail
    $env:INITIAL_ADMIN_PASSWORD = $password
    $password = $null
    $confirm = $null
}

Write-Host "Starting NextStop from $projectRoot" -ForegroundColor Cyan
Write-Host "Keep this window open. The app will be available at $appUrl"
if (-not $env:VERIFICATION_DEV_CODES) { $env:VERIFICATION_DEV_CODES = 'true' }
Write-Host 'Local verification mode is enabled: email links and SMS codes appear in the account page instead of being sent.' -ForegroundColor Yellow
& java -jar $jarPath
$appExitCode = $LASTEXITCODE
Remove-Item Env:INITIAL_ADMIN_USERNAME, Env:INITIAL_ADMIN_EMAIL, Env:INITIAL_ADMIN_PASSWORD -ErrorAction SilentlyContinue
exit $appExitCode
