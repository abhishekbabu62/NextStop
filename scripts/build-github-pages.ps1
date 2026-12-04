$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$staticRoot = Join-Path $projectRoot 'src\main\resources\static'
$docsRoot = Join-Path $projectRoot 'docs'

New-Item -ItemType Directory -Path $docsRoot -Force | Out-Null
Copy-Item -Path (Join-Path $staticRoot '*') -Destination $docsRoot -Recurse -Force

Get-ChildItem -LiteralPath $docsRoot -Filter '*.html' -File | ForEach-Object {
    $html = [System.IO.File]::ReadAllText($_.FullName)
    if ($html -notmatch '(?i)<base\s') {
        $html = $html.Replace('<head>', '<head>' + [Environment]::NewLine + '  <base href="./">')
    }
    $html = [regex]::Replace($html, '(?i)(href|src)="/', '$1="')
    $html = $html.Replace('url=/', 'url=./index.html')
    if ($html.Contains('<script src="api.js"></script>') -and -not $html.Contains('js/deployment-config.js')) {
        $html = $html.Replace('<script src="api.js"></script>', '<script src="js/deployment-config.js"></script><script src="api.js"></script>')
    }
    [System.IO.File]::WriteAllText($_.FullName, $html, [System.Text.UTF8Encoding]::new($false))
}

Get-ChildItem -LiteralPath $docsRoot -Filter '*.css' -Recurse -File | ForEach-Object {
    $css = [System.IO.File]::ReadAllText($_.FullName).Replace('url("/assets/', 'url("../assets/')
    [System.IO.File]::WriteAllText($_.FullName, $css, [System.Text.UTF8Encoding]::new($false))
}

$configPath = Join-Path $docsRoot 'js\deployment-config.js'
if (-not (Test-Path -LiteralPath $configPath)) {
    @'
// Set this to the HTTPS origin of your separately hosted NextStop Java API.
window.NS_API_BASE_URL = 'https://YOUR-BACKEND-HOST';
'@ | Set-Content -LiteralPath $configPath -Encoding utf8
}

$noJekyll = Join-Path $docsRoot '.nojekyll'
if (-not (Test-Path -LiteralPath $noJekyll)) { New-Item -ItemType File -Path $noJekyll | Out-Null }
Write-Host "GitHub Pages files are ready in $docsRoot"
Write-Host 'Before publishing, set docs/js/deployment-config.js to your HTTPS backend URL.'
