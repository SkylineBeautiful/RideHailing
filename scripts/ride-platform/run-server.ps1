param(
    [switch]$Test
)

$ErrorActionPreference = "Stop"
. (Join-Path $PSScriptRoot "common.ps1")

$javaHome = Resolve-JavaHome
$maven = Resolve-Maven
$projectRoot = Split-Path $PSScriptRoot -Parent
$serverRoot = Join-Path $projectRoot "server"

$envFiles = @(
    (Join-Path $projectRoot ".env"),
    (Join-Path $projectRoot "amap-runtime.env")
)
foreach ($envFile in $envFiles) {
    if (-not (Test-Path -LiteralPath $envFile)) {
        continue
    }
    Get-Content -LiteralPath $envFile | ForEach-Object {
        if ($_ -match '^([^#=]+)=(.*)$') {
            [Environment]::SetEnvironmentVariable(
                $Matches[1].Trim(),
                $Matches[2].Trim(),
                'Process'
            )
        }
    }
}

$env:JAVA_HOME = $javaHome
Push-Location $serverRoot
try {
    if ($Test) {
        & $maven test
    } else {
        & $maven spring-boot:run
    }
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Pop-Location
}

