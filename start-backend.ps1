$ErrorActionPreference = "Stop"

$root = (Resolve-Path $PSScriptRoot).Path
$backendDir = Join-Path $root "backend"

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
  throw "java not found. Please install/configure JDK 17 and ensure it is on PATH."
}

if (-not $env:JWT_SECRET) {
  Write-Host "JWT_SECRET is not set; generating a temporary one for this session..."
  $env:JWT_SECRET = ([Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N"))
}

Push-Location $backendDir
try {
  Write-Host "Starting backend (PostgreSQL)..."
  .\\mvnw.cmd spring-boot:run
} finally {
  Pop-Location
}

