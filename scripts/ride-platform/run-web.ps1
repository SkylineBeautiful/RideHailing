$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$npm = Enable-NodeToolchain
$webRoot = Join-Path (Split-Path $PSScriptRoot -Parent) "web"
$env:npm_config_cache = Join-Path (Split-Path $PSScriptRoot -Parent) ".npm-cache"

if (-not (Test-Path (Join-Path $webRoot "node_modules"))) {
    throw "Frontend dependencies are missing. Run .\scripts\install-web.ps1 first."
}

Push-Location $webRoot
try {
    & $npm run dev
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

