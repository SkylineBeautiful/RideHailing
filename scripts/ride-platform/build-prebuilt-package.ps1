$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$javaHome = Resolve-JavaHome
$maven = Resolve-Maven
$npm = Enable-NodeToolchain
$projectRoot = Split-Path $PSScriptRoot -Parent

$env:JAVA_HOME = $javaHome
$env:npm_config_cache = Join-Path $projectRoot ".npm-cache"

Push-Location (Join-Path $projectRoot "web")
try {
    & $npm run build
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

Push-Location (Join-Path $projectRoot "server")
try {
    & $maven -DskipTests package
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

$outputRoot = Join-Path $projectRoot "outputs"
$stage = Join-Path $outputRoot "ride-platform-prebuilt"
$resolvedOutputRoot = [System.IO.Path]::GetFullPath($outputRoot).TrimEnd('\') + '\'
$resolvedStage = [System.IO.Path]::GetFullPath($stage)
if (-not $resolvedStage.StartsWith($resolvedOutputRoot, [System.StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing to clean a staging directory outside outputs."
}

New-Item -ItemType Directory -Force -Path $outputRoot | Out-Null
if (Test-Path -LiteralPath $stage) {
    Remove-Item -LiteralPath $stage -Recurse -Force
}

New-Item -ItemType Directory -Force -Path (Join-Path $stage "artifacts") | Out-Null
Copy-Item (Join-Path $projectRoot "deploy") $stage -Recurse
Copy-Item (Join-Path $projectRoot ".env.example") $stage
Copy-Item (Join-Path $projectRoot "web\dist") (Join-Path $stage "artifacts\web") -Recurse

$jar = Get-ChildItem (Join-Path $projectRoot "server\target") -File -Filter "ride-platform-server-*.jar" |
    Where-Object { $_.Name -notlike "*.original" } |
    Select-Object -First 1
if (-not $jar) {
    throw "Backend JAR was not found."
}
Copy-Item $jar.FullName (Join-Path $stage "artifacts\ride-platform-server.jar")

$archive = Join-Path $outputRoot "ride-platform-prebuilt.zip"
if (Test-Path -LiteralPath $archive) {
    Remove-Item -LiteralPath $archive -Force
}
Compress-Archive -Path (Join-Path $stage "*") -DestinationPath $archive -CompressionLevel Optimal

Write-Host "Prebuilt deployment package: $archive"

