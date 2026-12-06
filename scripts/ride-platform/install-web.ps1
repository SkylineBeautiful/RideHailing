param(
    [switch]$Clean
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$npm = Enable-NodeToolchain
$projectRoot = Split-Path $PSScriptRoot -Parent
$webRoot = Join-Path $projectRoot "web"
$nodeModules = Join-Path $webRoot "node_modules"
$env:npm_config_cache = Join-Path (Split-Path $PSScriptRoot -Parent) ".npm-cache"

if ($Clean -and (Test-Path -LiteralPath $nodeModules)) {
    $resolvedWebRoot = [System.IO.Path]::GetFullPath($webRoot).TrimEnd('\') + '\'
    $resolvedNodeModules = [System.IO.Path]::GetFullPath($nodeModules)
    if (-not $resolvedNodeModules.StartsWith($resolvedWebRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to remove node_modules outside the web directory."
    }
    Remove-Item -LiteralPath $resolvedNodeModules -Recurse -Force
}

Push-Location $webRoot
try {
    & $npm install --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

