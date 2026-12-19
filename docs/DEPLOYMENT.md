# Deployment

## Локальный запуск без Docker (Windows)

Требования: JDK 21, Maven 3.9+, Node.js 22.12+ и npm. Для текущего рабочего
окружения пути по умолчанию уже настроены в скрипте и могут быть переопределены.

```powershell
powershell -ExecutionPolicy Bypass -File scripts/install-windows.ps1
```

Скрипт:

1. Выполняет `npm ci` и `npm run build` во `frontend/`.
2. Собирает backend (`mvn -B -ntp clean package -DskipTests`), встраивая
   `frontend/dist` в статику `app`.
3. Проверяет наличие `BOOT-INF/classes/static/index.html` в JAR.
4. Копирует JAR в `%LOCALAPPDATA%\DeveloperEcosystem\developer-ecosystem.jar`.
5. Создаёт `run.cmd` (запуск с `--spring.profiles.active=local`) и ярлыки
   `Developer Ecosystem.lnk` на Рабочем столе и в меню Пуск.

Параметры: `-JdkHome`, `-MavenCmd`, `-InstallDir`. Локальный профиль использует
H2 file database в `%USERPROFILE%\.developer-ecosystem\data`, `spring.cache.type=simple`
и отключённый Redis. UI и API доступны на http://localhost:8080.

## Docker Compose: dev

```bash
docker compose up --build -d
```

Сервисы:

- `postgres` (PostgreSQL 17, healthcheck `pg_isready`, volume `postgres-data`,
  порт только `127.0.0.1:${POSTGRES_PORT:-5432}`);
- `redis` (Redis 7, healthcheck `redis-cli ping`, volume `redis-data`, порт только
  `127.0.0.1:${REDIS_PORT:-6379}`);
- `backend` (non-root образ, встроенный `HEALTHCHECK` по `/actuator/health`,
  зависит от healthy postgres/redis, порт `127.0.0.1:${BACKEND_PORT:-8080}`);
- `frontend` (nginx-unprivileged, `HEALTHCHECK` по `/healthz`, порт
  `${FRONTEND_PORT:-3000}:8080`, проксирует `/api/` на `backend:8080`, зависит
  от healthy backend).

Все сервисы подключены к изолированной сети `ecosystem`. Остановка:
`docker compose down` (с удалением данных — `docker compose down -v`).

## Docker Compose: prod

```bash
cp .env.example .env
# заполните POSTGRES_*, JWT_SECRET, CORS_ALLOWED_ORIGINS, DOMAIN
docker compose -f docker-compose.prod.yml --profile prod up -d --build
```

Отличия от dev:

- PostgreSQL и Redis **не публикуют порты** — доступны только во внутренней сети
  `ecosystem-internal`;
- backend работает с `SPRING_PROFILES_ACTIVE=prod` и `application-prod.yml`:
  обязательные env-переменные без дефолтов, Swagger UI/OpenAPI отключены по
  умолчанию (`SWAGGER_ENABLED=false`), ECS structured logging;
- Caddy (`deploy/Caddyfile`) принимает HTTP/HTTPS на портах 80/443, терминирует
  TLS (автоматический сертификат для `DOMAIN`), проксирует `/api/*` и
  `/actuator/health*` на backend, остальное — на frontend, добавляет HSTS и
  security-заголовки;
- volumes: `postgres-data`, `redis-data`, `caddy-data`, `caddy-config`;
- `restart: unless-stopped` для всех сервисов; сервисы backend/frontend/proxy
  включены профилем `prod`.

Обязательные переменные `.env` (см. `.env.example`): `POSTGRES_DB`,
`POSTGRES_USER`, `POSTGRES_PASSWORD`, `DOMAIN`, `JWT_SECRET` (минимум 32 байта,
уникальный), `CORS_ALLOWED_ORIGINS`, опционально `SWAGGER_ENABLED`,
`BACKEND_IMAGE`, `FRONTEND_IMAGE`.

## Actuator, health и graceful shutdown

- `management.endpoints.web.exposure.include=health,info`;
- `management.endpoint.health.probes.enabled=true` — доступны
  `/actuator/health/liveness` и `/actuator/health/readiness`;
- `management.endpoint.health.show-details=when_authorized`;
- `/actuator/health` и `/actuator/health/**` публичны, остальные
  `/actuator/**` требуют `ROLE_ADMIN`;
- `server.shutdown=graceful` и `spring.lifecycle.timeout-per-shutdown-phase=30s`.

## Сборка образов и реестр GHCR

CI (`.github/workflows/ci.yml`) на каждый push/PR запускает:

- `build` — `mvn -B clean test` на `ubuntu-latest` (Docker доступен, поэтому
  Testcontainers-тест Postgres+Redis выполняется, а не пропускается);
- `frontend` — `npm ci`, `npm run typecheck`, `npm test`, `npm run build`;
- `docker` — `docker build` backend и frontend образов без push (ловит поломки
  Dockerfile на PR).

Релизный workflow `.github/workflows/release-docker.yml` запускается вручную
(`workflow_dispatch`) или на теги `v*`. Он логинится в `ghcr.io` с
`GITHUB_TOKEN` (`packages: write`) и публикует:

- `ghcr.io/<lowercase-owner>/developer-ecosystem-backend`
- `ghcr.io/<lowercase-owner>/developer-ecosystem-frontend`

Теги: git-тег, имя ветки, `sha-<commit>` и `latest`. Для использования готовых
образов в prod задайте `BACKEND_IMAGE` и `FRONTEND_IMAGE` в `.env`.

## Проверки перед релизом

```bash
mvn clean test

cd frontend
npx tsc --noEmit
npm test
npm run build
```

Swagger UI (dev): http://localhost:8080/swagger-ui.html; OpenAPI:
http://localhost:8080/v3/api-docs. В prod по умолчанию отключён; включать
`SWAGGER_ENABLED=true` следует только осознанно (эндпоинты документации
разрешаются в `SecurityConfig` без JWT).
