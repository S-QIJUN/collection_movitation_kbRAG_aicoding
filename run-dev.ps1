$ErrorActionPreference = 'Stop'

$root = $PSScriptRoot
$backendScript = Join-Path $root 'scripts\run-backend.ps1'
$frontendScript = Join-Path $root 'scripts\run-frontend.ps1'

function Test-PortListening {
    param([int]$Port)
    return [bool](Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
}

function Test-BackendReady {
    try {
        $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8080/api/health' -TimeoutSec 2
        return $health.status -eq 'ok'
    } catch {
        return $false
    }
}

function Test-FrontendReady {
    try {
        $response = Invoke-WebRequest -Uri 'http://127.0.0.1:5173/' -UseBasicParsing -TimeoutSec 2
        return $response.StatusCode -eq 200
    } catch {
        return $false
    }
}

Write-Host ''
Write-Host 'LiuYin / Collection Motivation KB' -ForegroundColor Yellow
Write-Host '---------------------------------' -ForegroundColor DarkGray

if (Test-BackendReady) {
    Write-Host 'Backend already listening on http://127.0.0.1:8080' -ForegroundColor Green
} elseif (Test-PortListening 8080) {
    Write-Warning 'Port 8080 is occupied by another process. Backend was not started.'
} else {
    Start-Process powershell.exe `
        -WorkingDirectory $root `
        -ArgumentList "-NoExit -ExecutionPolicy Bypass -File `"$backendScript`""
    Write-Host 'Backend window started: http://127.0.0.1:8080' -ForegroundColor Cyan
}

if (Test-FrontendReady) {
    Write-Host 'Frontend already listening on http://127.0.0.1:5173' -ForegroundColor Green
} elseif (Test-PortListening 5173) {
    Write-Warning 'Port 5173 is occupied by another process. Frontend was not started.'
} else {
    Start-Process powershell.exe `
        -WorkingDirectory $root `
        -ArgumentList "-NoExit -ExecutionPolicy Bypass -File `"$frontendScript`""
    Write-Host 'Frontend window started: http://127.0.0.1:5173' -ForegroundColor Cyan
}

Write-Host ''
Write-Host 'Open http://127.0.0.1:5173 after both windows report ready.' -ForegroundColor Yellow
Write-Host 'Do not run CollectionMotivationApplication.java with plain javac/java.' -ForegroundColor DarkGray
