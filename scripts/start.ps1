# GreenLoop start script (PowerShell)
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location (Join-Path $root "backend")

if (-not (Test-Path "target\greenloop.jar")) {
    Write-Host "Building backend..." -ForegroundColor Cyan
    mvn -gs ..\scripts\settings.xml -s ..\scripts\settings.xml -q -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw "Maven build failed" }
}

Write-Host "GreenLoop: http://127.0.0.1:8081/u/login" -ForegroundColor Green
Start-Process "http://127.0.0.1:8081/u/login"
java -jar target\greenloop.jar
