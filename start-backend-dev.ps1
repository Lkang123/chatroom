$ErrorActionPreference = "Stop"

$root = (Resolve-Path $PSScriptRoot).Path
$backendDir = Join-Path $root "backend"
$toolsDir = Join-Path $root ".tools"
$jdkHome = Join-Path $toolsDir "jdk-17"
$javaExe = Join-Path $jdkHome "bin\\java.exe"

$defaultJdkZipUrl = "https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.10%2B7/OpenJDK17U-jdk_x64_windows_hotspot_17.0.10_7.zip"
$jdkZipUrl = if ($env:JDK17_ZIP_URL) { $env:JDK17_ZIP_URL } else { $defaultJdkZipUrl }
$jdkZipPath = Join-Path $toolsDir "jdk17.zip"
$extractDir = Join-Path $toolsDir "jdk17-extract"

New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null

if (-not (Test-Path $javaExe)) {
  if (-not (Test-Path $jdkZipPath)) {
    Write-Host "Downloading portable JDK 17 zip..."
    Invoke-WebRequest -Uri $jdkZipUrl -OutFile $jdkZipPath
  }

  if (Test-Path $extractDir) {
    Remove-Item -Recurse -Force $extractDir
  }
  New-Item -ItemType Directory -Force -Path $extractDir | Out-Null

  Write-Host "Extracting JDK..."
  Expand-Archive -Path $jdkZipPath -DestinationPath $extractDir -Force

  $top = Get-ChildItem -Path $extractDir -Directory | Select-Object -First 1
  if (-not $top) { throw "Failed to locate extracted JDK directory under $extractDir" }

  if (Test-Path $jdkHome) {
    Remove-Item -Recurse -Force $jdkHome
  }
  Move-Item -Path $top.FullName -Destination $jdkHome
}

if (-not (Test-Path $javaExe)) {
  throw "JDK setup failed: $javaExe not found. You can override download url via `$env:JDK17_ZIP_URL`."
}

$env:JAVA_HOME = $jdkHome
$env:Path = "$($env:JAVA_HOME)\\bin;$($env:Path)"

if (-not $env:JWT_SECRET) {
  $env:JWT_SECRET = ([Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N"))
}

Push-Location $backendDir
try {
  Write-Host "Starting backend (Spring profile: dev, DB: H2 in-memory)..."
  .\\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
} finally {
  Pop-Location
}

