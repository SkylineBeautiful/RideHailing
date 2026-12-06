$ErrorActionPreference = "Stop"

function Resolve-JavaHome {
    $java = Get-Command java.exe -ErrorAction SilentlyContinue
    if (-not $java) {
        throw "Java was not found. Install JDK 17 and reopen the terminal."
    }
    return Split-Path (Split-Path $java.Source -Parent) -Parent
}

function Resolve-Maven {
    $maven = Get-Command mvn.cmd -ErrorAction SilentlyContinue
    if ($maven) {
        return $maven.Source
    }

    $wrapperRoot = Join-Path $env:USERPROFILE ".m2\wrapper\dists"
    if (Test-Path $wrapperRoot) {
        $candidate = Get-ChildItem -Path $wrapperRoot -Recurse -File -Filter "mvn.cmd" |
            Select-Object -First 1
        if ($candidate) {
            return $candidate.FullName
        }
    }

    throw "Maven was not found. Install Maven 3.8 or later and reopen the terminal."
}

function Resolve-Npm {
    $npm = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if ($npm) {
        return $npm.Source
    }

    $knownNpm = "C:\Program Files\Huawei\DevEco Studio\tools\node\npm.cmd"
    if (Test-Path $knownNpm) {
        return $knownNpm
    }

    throw "npm was not found. Install Node.js 20 LTS and reopen the terminal."
}

function Enable-NodeToolchain {
    $npm = Resolve-Npm
    $nodeDirectory = Split-Path $npm -Parent
    $nodeExecutable = Join-Path $nodeDirectory "node.exe"
    if (-not (Test-Path $nodeExecutable)) {
        throw "node.exe was not found next to npm.cmd."
    }

    $env:Path = "$nodeDirectory;$env:Path"
    return $npm
}

