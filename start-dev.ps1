$ErrorActionPreference = "Stop"

$root = (Resolve-Path $PSScriptRoot).Path

Start-Process powershell -WorkingDirectory $root -ArgumentList @(
  "-NoExit",
  "-ExecutionPolicy", "Bypass",
  "-File", (Join-Path $root "start-backend-dev.ps1")
)

Start-Process powershell -WorkingDirectory $root -ArgumentList @(
  "-NoExit",
  "-ExecutionPolicy", "Bypass",
  "-File", (Join-Path $root "start-frontend.ps1")
)

Write-Host "Started two terminals:"
Write-Host "- backend: http://localhost:8080 (Swagger: /swagger-ui/)"
Write-Host "- frontend: http://127.0.0.1:3000"

