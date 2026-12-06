$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$javaHome = Resolve-JavaHome
$maven = Resolve-Maven
$npm = Enable-NodeToolchain
$projectRoot = Split-Path $PSScriptRoot -Parent
$env:JAVA_HOME = $javaHome
$env:npm_config_cache = Join-Path $projectRoot ".npm-cache"

Push-Location (Join-Path $projectRoot "server")
try {
    & $maven test
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

Push-Location (Join-Path $projectRoot "web")
try {
    if (-not (Test-Path "node_modules")) {
        & $npm install --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) {
            exit $LASTEXITCODE
        }
    }
    & $npm run build
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

Write-Host "Backend tests and frontend build passed."

