$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $projectRoot 'backend'
Set-Location $backendDir

if (-not $env:DEEPSEEK_API_KEY) {
    $env:DEEPSEEK_API_KEY = [Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'User')
    if (-not $env:DEEPSEEK_API_KEY) {
        $env:DEEPSEEK_API_KEY = [Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'Machine')
    }
    if ($env:DEEPSEEK_API_KEY) {
        Write-Host 'Loaded DEEPSEEK_API_KEY from the persisted user environment.' -ForegroundColor Green
    } else {
        Write-Warning 'DEEPSEEK_API_KEY is not set. Manual editing still works, but AI generation and search will return 503.'
    }
}

function Test-Java17 {
    param([string]$JavaHome)

    $javaExe = Join-Path $JavaHome 'bin\java.exe'
    if (-not (Test-Path $javaExe)) { return $false }

    $previousPreference = $ErrorActionPreference
    try {
        # java -version writes to stderr; Windows PowerShell can otherwise turn
        # that into a terminating NativeCommandError when ErrorActionPreference=Stop.
        $ErrorActionPreference = 'Continue'
        $version = (& $javaExe -version 2>&1 | Out-String)
    } finally {
        $ErrorActionPreference = $previousPreference
    }

    return $version -match 'version "17\.'
}

$javaHome = $null

if ($env:JAVA_HOME -and (Test-Java17 $env:JAVA_HOME)) {
    $javaHome = $env:JAVA_HOME
}

if (-not $javaHome) {
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if ($javaCommand) {
        $candidateHome = Split-Path -Parent (Split-Path -Parent $javaCommand.Source)
        if (Test-Java17 $candidateHome) {
            $javaHome = $candidateHome
        }
    }
}

if (-not $javaHome) {
    $searchRoots = @(
        'C:\Program Files\Java',
        'C:\Program Files\Eclipse Adoptium',
        'D:\laboratory\tool'
    )
    foreach ($root in $searchRoots) {
        if (-not (Test-Path $root)) { continue }
        $candidate = Get-ChildItem $root -Directory -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -match 'jdk.*17|17.*jdk' } |
            Select-Object -First 1
        if ($candidate -and (Test-Java17 $candidate.FullName)) {
            $javaHome = $candidate.FullName
            break
        }
    }
}

if (-not $javaHome) {
    throw 'JDK 17 was not found. Install JDK 17 or set JAVA_HOME to a JDK 17 directory.'
}

$env:JAVA_HOME = $javaHome
Write-Host "Using JAVA_HOME=$javaHome" -ForegroundColor Cyan

# Check the project health endpoint first; this is more reliable than process
# inspection on Windows and also avoids starting a duplicate server.
try {
    $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/health' -TimeoutSec 3
    if ($health.status -eq 'ok') {
        Write-Host 'Backend is already running on http://127.0.0.1:8080' -ForegroundColor Green
        exit 0
    }
} catch {
    # No healthy backend yet; continue to port validation and startup.
}

$existing = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($existing) {
    Write-Error 'Port 8080 is occupied by another process. Stop it or change server.port in application.yml.'
    exit 1
}

Write-Host 'Starting Spring Boot on http://127.0.0.1:8080 ...' -ForegroundColor Cyan
mvn spring-boot:run
exit $LASTEXITCODE
