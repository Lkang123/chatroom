# Production Deploy (Docker Compose)

This repo contains a production-ready `docker-compose.production.yml` that runs:
- Postgres
- Spring Boot backend
- Nginx serving the frontend and reverse-proxying API + WebSocket

## 1) Server prerequisites

- Docker + Docker Compose v2
- Ports open: `80` (and `443` if you later enable HTTPS)

## 2) Deploy

```bash
mkdir -p /opt/chatroom && cd /opt/chatroom
git clone -b Production https://github.com/Lkang123/chatroom.git
cd chatroom

cp .env.production.example .env.production
vi .env.production

docker compose -f docker-compose.production.yml --env-file .env.production up -d --build
```

Then visit `http://<server-ip>/`.

## 3) Update

```bash
cd /opt/chatroom/chatroom
git pull
docker compose -f docker-compose.production.yml --env-file .env.production up -d --build
```

## Notes

- Frontend talks to backend via `/api/*` and WebSocket `/ws`.
- Default admin email is `ADMIN_EMAIL` (default `alex@example.com`).

