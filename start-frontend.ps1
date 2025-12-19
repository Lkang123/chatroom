$ErrorActionPreference = "Stop"

$root = (Resolve-Path $PSScriptRoot).Path

Push-Location $root
try {
  if (-not (Test-Path (Join-Path $root "node_modules"))) {
    Write-Host "Installing frontend dependencies..."
    npm install
  }
  Write-Host "Starting frontend (Vite)..."
  npm run dev -- --host 127.0.0.1 --port 3000
} finally {
  Pop-Location
}
