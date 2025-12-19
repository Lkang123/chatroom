# Chatroom

Full stack chatroom demo:

- Frontend: Vue 3 + Vite + Tailwind (`http://127.0.0.1:3000`)
- Backend: Spring Boot + JWT + WebSocket(STOMP) (`http://localhost:8080`)
- DB (default): PostgreSQL (`localhost:5432`, db `chatroom`)

## Prerequisites

- Node.js 20+ (with `npm`)
- JDK 17
- Docker Desktop (for PostgreSQL), or a local PostgreSQL instance

## Start (full mode: Docker PostgreSQL)

1. Start Docker Desktop (make sure the Docker engine is running).
2. Start PostgreSQL:
   - PowerShell: `powershell -ExecutionPolicy Bypass -File .\start-postgres-docker.ps1`
3. Start backend:
   - PowerShell: `powershell -ExecutionPolicy Bypass -File .\start-backend.ps1`
4. Start frontend:
   - PowerShell: `powershell -ExecutionPolicy Bypass -File .\start-frontend.ps1`

Then open `http://127.0.0.1:3000`.

Test account: `alex@example.com` / `123456`.

## Start (dev mode: no Docker / no PostgreSQL)

If you can't run Docker/PostgreSQL, use the in-memory H2 profile:

- Backend (H2): `powershell -ExecutionPolicy Bypass -File .\start-backend-dev.ps1`
- Frontend: `powershell -ExecutionPolicy Bypass -File .\start-frontend.ps1`

## Useful URLs

- Swagger UI: `http://localhost:8080/swagger-ui/`
- WebSocket endpoint: `ws://localhost:8080/ws` (SockJS: `http://localhost:8080/ws-sockjs`)

