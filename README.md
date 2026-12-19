# Developer Ecosystem

[![CI](https://github.com/AndrewAntepa/DevoloperEcosystem/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/AndrewAntepa/DevoloperEcosystem/actions/workflows/ci.yml)

**Developer Ecosystem** — модульный монолит для управления разработкой и
эксплуатацией сервисов: единая авторизация, проекты и техническая документация,
сбор ошибок с группировкой и статистикой, учёт серверов и деплоев, релизы с
PatchNote и резервные копии. Проект демонстрирует практики Java Backend
разработки: строгие границы модулей, PostgreSQL-схемы на модуль, Flyway,
событийную интеграцию, безопасность, наблюдаемость, Docker/Compose и CI/CD.

## Стек

- **Backend:** Java 21, Spring Boot 3.x, Spring Security + JWT (`jjwt` HS256),
  Spring Data JPA, Flyway, Spring Cache + Redis, Spring Boot Actuator
- **База данных:** PostgreSQL 17 (одна БД, отдельная схема на модуль), H2 в
  режиме PostgreSQL для тестов и локального Windows-режима
- **Frontend:** React 19 + TypeScript, Vite, Vitest + Testing Library
- **SDK:** `devpulse-sdk` на `java.net.http.HttpClient` без Spring/JPA
- **Тестирование:** JUnit 5, Mockito, AssertJ, ArchUnit, Testcontainers
- **Инфраструктура:** Docker, Docker Compose (dev/prod), Caddy (HTTPS),
  GitHub Actions, GHCR, Windows PowerShell installer

## Архитектура

```mermaid
flowchart LR
  UI["React + TypeScript Frontend"] -->|"REST /api"| MONO

  subgraph MONO["Spring Boot modular monolith (app)"]
    CORE["Core<br/>auth, JWT, roles, module registry"]
    DV["DevVault<br/>projects, notes, docs, ADR"]
    DP["DevPulse<br/>services, errors, groups, stats"]
    AD["AppDock<br/>servers, deployments, logs"]
    SB["SafeBox<br/>backups, releases, PatchNote"]
    SH["Shared<br/>DeploymentCompletedEvent, ProjectAccessApi, PageQuery"]
    DV -.->|"MonitoringSummaryApi"| DP
    DV -->|"implements ProjectAccessApi"| SH
    DP --> SH
    AD --> SH
    SB --> SH
    AD -->|"DeploymentCompletedEvent (AFTER_COMMIT)"| SB
  end

  SDK["devpulse-sdk (Java 21)"] -->|"POST /ingest/errors + X-API-Key"| DP

  subgraph PG["PostgreSQL 17 — one database, isolated schemas"]
    S1["core"]
    S2["devvault"]
    S3["devpulse"]
    S4["appdock"]
    S5["safebox"]
  end

  CORE --> S1
  DV --> S2
  DP --> S3
  AD --> S4
  SB --> S5
  DP --> REDIS[("Redis<br/>monitoringSummary cache + ingest rate limit")]
```

Подробно: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Модули: реализовано и Roadmap

| Модуль | Реализовано сейчас | Roadmap (не реализовано) |
|---|---|---|
| `core` | Регистрация/логин, JWT HS256, роли `USER`/`ADMIN`, BCrypt, реестр модулей, feature toggles, ProblemDetail-ошибки | Управление пользователями и ролями через API, refresh/revocation токенов, MFA |
| `devvault` | CRUD проектов, overview с опциональной сводкой DevPulse, заметки/документация/ADR (`NOTE`/`DOC`/`ADR`) с фильтром и проверкой владельца | Полнотекстовый поиск, вложения, версионирование заметок, публичный API проектов |
| `devpulse` | Сервисы и API-ключи (SHA-256, ротация/отзыв), приём ошибок с fingerprint, фильтры `level`/`from`/`to`, пагинация, группировка, статистика, rate limiting, кэш сводки | Полноценный APM (трейсы/метрики), алерты и уведомления, retention-политики, поиск по стеку |
| `appdock` | Серверы, деплои с логами и `previousDeploymentId`, порт `DeploymentExecutor` с безопасной `MetadataOnlyDeploymentExecutor`, событие успешного деплоя | Реальный SSH/agent-деплой (ServerPilot), управление контейнерами, откаты и approvals |
| `safebox` | Бэкапы (метаданные), авто-релизы из события деплоя, ручное создание релиза, PatchNote, проверка владельца | Реальные S3/файловые бэкапы, restore, расписание, шифрование и проверка целостности |
| `shared` | `DeploymentCompletedEvent`, `ProjectAccessApi`, `PageQuery` без зависимостей от фреймворков | Outbox/внешняя шина событий при выделении сервисов |
| `devpulse-sdk` | Java 21 клиент: таймауты, async, `AutoCloseable`, `reportErrorSafely`, `failSilently` | Пакетная отправка, circuit breaker, метрики клиента |
| `app` + инфраструктура | Actuator health/info и пробы, graceful shutdown, prod-профиль, Docker dev/prod, Caddy TLS, CI/CD и GHCR | Kubernetes/Helm, OpenTelemetry-трейсинг, полноценный APM-мониторинг |

## Быстрый старт

Требования: JDK 21, Maven 3.9+, Node.js 22.12+ (рекомендуется 24) и npm,
Docker с Docker Compose (для контейнерного запуска).

### Docker Compose (dev)

```bash
docker compose up --build -d
```

- UI: http://localhost:3000
- Backend API: http://localhost:8080
- Swagger UI (dev): http://localhost:8080/swagger-ui.html
- PostgreSQL и Redis опубликованы только на `127.0.0.1`

Остановить: `docker compose down`.

### Docker Compose (prod-заготовка)

```bash
cp .env.example .env
# заполните секреты и DOMAIN в .env
docker compose -f docker-compose.prod.yml --profile prod up -d --build
```

Production-стек не публикует PostgreSQL и Redis наружу, использует `prod`
профиль backend, Caddy reverse proxy с автоматическим HTTPS/TLS и
`application-prod.yml` с обязательными env-переменными. Swagger UI в prod
отключён по умолчанию (`SWAGGER_ENABLED=false`). Подробнее:
[docs/DEPLOYMENT.md](docs/DEPLOYMENT.md).

### Локальная установка на Windows (без Docker)

```powershell
powershell -ExecutionPolicy Bypass -File scripts/install-windows.ps1
```

Скрипт собирает frontend и backend, устанавливает приложение в
`%LOCALAPPDATA%\DeveloperEcosystem`, создаёт ярлыки и запускает JAR с профилем
`local` (H2 file DB в `%USERPROFILE%\.developer-ecosystem\data`, без Redis).
Приложение открывается на http://localhost:8080. Пути к JDK/Maven можно
переопределить через `-JdkHome`, `-MavenCmd`, `-InstallDir`.

### Тесты и проверки

```bash
mvn clean test

cd frontend
npm ci
npx tsc --noEmit
npm test
npm run build
```

`mvn clean test` не требует Docker: используется профиль `test` и H2 в режиме
PostgreSQL. `PostgresAndRedisIntegrationTest` на Testcontainers автоматически
пропускается без Docker и выполняется в GitHub Actions на `ubuntu-latest`.

### Swagger UI

В dev-профиле: http://localhost:8080/swagger-ui.html и OpenAPI JSON
http://localhost:8080/v3/api-docs. Нажмите **Authorize** и вставьте JWT из
`POST /api/v1/auth/login`. В production Swagger UI/OpenAPI отключены по
умолчанию.

## Демо-сценарий (сквозной путь пользователя)

1. **Регистрация и логин (Core).** Откройте UI (`/register` → `/login`) или
   вызовите `POST /api/v1/auth/register`, затем `POST /api/v1/auth/login`.
   Сохраните `accessToken`; в Swagger UI нажмите **Authorize**.
2. **Проект в DevVault.** Создайте проект в разделе **DevVault** (или
   `POST /api/v1/devvault/projects`). При желании добавьте заметку/документацию/ADR
   в секции «Заметки», отфильтруйте по типу `NOTE`/`DOC`/`ADR`.
3. **Деплой в AppDock и авто-релиз в SafeBox.** В **AppDock** создайте сервер,
   затем деплой со статусом `SUCCESS`, при необходимости с `logOutput`.
   Backend публикует `DeploymentCompletedEvent` после коммита транзакции, и
   **SafeBox** автоматически создаёт релиз. В **SafeBox** откройте релиз,
   заполните PatchNote (`PUT /api/v1/safebox/releases/{id}/patch-note`) и при
   желании создайте ручной релиз или бэкап.
4. **Сервис в DevPulse и ошибка через SDK.** В **DevPulse** создайте сервис,
   привязанный к проекту, и сохраните показанный один раз API key. Отправьте
   ошибку через `devpulse-sdk` (или UI-форму ingest):

   ```java
   try (DevPulseClient client = DevPulseClient.builder()
           .baseUrl("http://localhost:8080")
           .apiKey(apiKey)
           .timeout(Duration.ofSeconds(5))
           .build()) {
       client.reportError(ErrorLevel.ERROR, "Database unavailable", stackTrace);
   }
   ```

5. **Аналитика и сводка.** В **DevPulse** откройте ошибки сервиса: доступны
   фильтр по уровню, переключатель «События / Группы» и панель статистики
   (`GET /api/v1/devpulse/services/{id}/errors`, `.../error-groups`, `.../stats`).
   В **DevVault** нажмите **Overview** у проекта — сводка покажет количество
   сервисов и ошибок. Ключ сервиса можно ротировать или отозвать кнопками в
   DevPulse; после отзыва старый ключ сразу отклоняется.

## Документация

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — границы модулей, 4 слоя,
  ArchUnit, событийная модель, готовность к микросервисам
- [docs/SECURITY.md](docs/SECURITY.md) — JWT, роли, IDOR/ProjectAccessApi,
  API-ключи, rate limiting, изоляция БД/Redis
- [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) — dev/prod Compose, Caddy HTTPS,
  Actuator, graceful shutdown, CI/CD и GHCR, Windows installer
- [docs/ROADMAP.md](docs/ROADMAP.md) — честный план развития модулей
- Модули: [core](docs/core.md), [devvault](docs/devvault.md),
  [devpulse](docs/devpulse.md), [appdock](docs/appdock.md),
  [safebox](docs/safebox.md), [shared](docs/shared.md),
  [devpulse-sdk](docs/devpulse-sdk.md)
