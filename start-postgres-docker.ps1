$ErrorActionPreference = "Stop"

$containerName = "chatroom-postgres"
$db = "chatroom"
$user = "postgres"
$pass = "chatpass"
$port = 5432

Write-Host "Checking Docker engine..."
try {
  docker info | Out-Null
} catch {
  throw "Docker engine is not running. Please start Docker Desktop first, then retry."
}

$existing = docker ps -a --filter "name=^/$containerName$" --format "{{.Names}}"
if ($existing -eq $containerName) {
  $running = docker ps --filter "name=^/$containerName$" --format "{{.Names}}"
  if ($running -eq $containerName) {
    Write-Host "PostgreSQL container is already running: $containerName"
  } else {
    Write-Host "Starting existing container: $containerName"
    docker start $containerName | Out-Null
  }
} else {
  Write-Host "Creating PostgreSQL container: $containerName"
  docker run -d `
    --name $containerName `
    -e "POSTGRES_DB=$db" `
    -e "POSTGRES_USER=$user" `
    -e "POSTGRES_PASSWORD=$pass" `
    -p "${port}:5432" `
    -v "chatroom_pgdata:/var/lib/postgresql/data" `
    postgres:16
}

Write-Host "PostgreSQL ready on localhost:$port (db=$db user=$user pass=$pass)"

