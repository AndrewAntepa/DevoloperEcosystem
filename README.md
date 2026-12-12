# Developer Ecosystem

[![CI](https://github.com/AndrewAntepa/DevoloperEcosystem/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/AndrewAntepa/DevoloperEcosystem/actions/workflows/ci.yml)

Модульный монолит для управления разработкой: авторизация, проекты, мониторинг,
деплой и резервные копии. Все бизнес-модули живут в одном приложении, но
изолированы по пакетам, схемам PostgreSQL и публичным контрактам.

## Архитектура

Монолит разделён на модули с четырьмя слоями:

- `api` — REST-контроллеры, DTO, публичные контракты и события;
- `application` — use-cases и транзакционные границы;
- `domain` — сущности, правила и интерфейсы репозиториев;
- `infrastructure` — JPA-адаптеры, конфигурация и Flyway-миграции.

Правила изоляции:

- каждый модуль работает только со своей схемой PostgreSQL;
- между модулями нет внешних ключей — только логические UUID-связи;
- модуль может использовать только публичный пакет `api` другого модуля;
- сквозные сценарии связываются через события;
- границы проверяются `ArchitectureTest` (ArchUnit).

## Модули

| Модуль | Назначение | Схема БД |
|---|---|---|
| `core` | Пользователи, JWT-авторизация, роли и настройки | `core` |
| `devvault` | Проекты, заметки и база знаний | `devvault` |
| `devpulse` | Сервисы, ошибки и мониторинг | `devpulse` |
| `appdock` | Серверы и деплои | `appdock` |
| `safebox` | Бэкапы и релизы | `safebox` |
| `devpulse-sdk` | Лёгкий Java SDK для DevPulse ingest | — |
| `shared` | Общие интеграционные события | — |
| `app` | Spring Boot entry point, OpenAPI и тесты | — |

Связи между модулями:

- `core` выдаёт JWT, который используют защищённые эндпоинты остальных модулей;
- `devvault` опционально читает сводку из `devpulse.api.MonitoringSummaryApi`;
- `appdock` публикует `DeploymentCompletedEvent` из `shared`;
- `safebox` слушает это событие и автоматически создаёт релиз.

## Feature Toggles

Бизнес-модули можно включать и выключать через `ecosystem.modules.*.enabled`.
По умолчанию все флаги включены.

| Property | Модуль | По умолчанию |
|---|---|---|
| `ecosystem.modules.devvault.enabled` | `devvault` | `true` |
| `ecosystem.modules.devpulse.enabled` | `devpulse` | `true` |
| `ecosystem.modules.appdock.enabled` | `appdock` | `true` |
| `ecosystem.modules.safebox.enabled` | `safebox` | `true` |

Отключённый модуль не регистрирует свои контроллеры, сервисы, репозитории и
слушатели событий, а его Flyway-миграции не выполняются. Например:

```bash
ECOSYSTEM_MODULES_DEVPULSE_ENABLED=false java -jar app/target/app-0.1.0-SNAPSHOT.jar
```

или:

```bash
java -jar app/target/app-0.1.0-SNAPSHOT.jar --ecosystem.modules.devpulse.enabled=false
```

Статус модулей доступен через защищённый `GET /api/v1/core/modules`:

```json
[
  {"name": "devvault", "enabled": true},
  {"name": "devpulse", "enabled": false},
  {"name": "appdock", "enabled": true},
  {"name": "safebox", "enabled": true}
]
```

Без `devpulse` модуль `devvault` продолжает работать, но его `overview`
возвращается без блока `monitoring`.

## Кэширование и Rate Limiting

Сводка мониторинга кэшируется в `monitoringSummary` на 60 секунд. Кэш
инвалидируется при создании сервиса и при приёме новой ошибки, если сервис
привязан к проекту.

Приём ошибок ограничен по количеству запросов на сервис —
`ecosystem.devpulse.ingest-rate-limit-per-minute` (по умолчанию `60`). При
превышении возвращается `429 Too Many Requests` в формате `ProblemDetail`.

- при `ecosystem.redis.enabled=true` используется Redis (`StringRedisTemplate`);
- при `ecosystem.redis.enabled=false` — in-memory limiter.

Тестовый профиль использует `spring.cache.type=simple`, отключает Redis
автоконфигурацию и работает без Docker.

## DevPulse SDK

Для внешних Java-сервисов есть модуль `devpulse-sdk` на чистом Java 21 и
`java.net.http.HttpClient` (без Spring/JPA):

```java
DevPulseClient client = DevPulseClient.builder()
        .baseUrl("http://localhost:8080")
        .apiKey(apiKey)
        .build();

client.reportError(ErrorLevel.ERROR, "Database unavailable", stackTrace);
```

Подробнее: `docs/devpulse-sdk.md`.

## Стек

- Java 21
- Spring Boot 3.x
- Spring Security + JWT (`jjwt`)
- Spring Data JPA + PostgreSQL
- Spring Cache + Redis
- Flyway
- H2 (тесты и локальный режим)
- springdoc-openapi / Swagger UI
- Vite + React + TypeScript
- JUnit 5, Mockito, ArchUnit
- Docker Compose

## Запуск

### Требования

- JDK 21
- Maven 3.9+
- Node.js 22.12+ (рекомендуется 24) и npm
- Docker с Docker Compose

### 1. Весь стек в Docker

```bash
docker compose up --build -d
```

Поднимаются backend, frontend, PostgreSQL 17 и Redis 7:

- UI: http://localhost:3000
- backend API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

Frontend-контейнер (nginx) раздаёт SPA и проксирует `/api/` на backend.

Остановить стек:

```bash
docker compose down
```

### 2. Инфраструктура для локальной разработки

```bash
docker compose up -d postgres redis
```

Параметры по умолчанию совпадают с `application.yml`:

- база: `developer_ecosystem`
- пользователь: `devecosystem`
- пароль: `devecosystem`
- порт: `5432`

### 3. Тесты

```bash
mvn clean test
```

Тестам не нужен Docker: используется профиль `test` и H2 в режиме PostgreSQL.

### 4. Backend

```bash
mvn clean package
java -jar app/target/app-0.1.0-SNAPSHOT.jar
```

Приложение будет доступно на `http://localhost:8080`. Для default-профиля нужны
PostgreSQL и Redis; для автономного режима используйте `application-local.yml`
или установщик для Windows ниже.

### 5. Frontend

```bash
cd frontend
npm ci
npm run dev
```

Frontend откроется на `http://localhost:5173`. Vite проксирует `/api` на
`http://localhost:8080`, поэтому backend должен быть запущен. Для прямых
запросов с фронтенда в CORS разрешён origin `http://localhost:5173`.

Доступны вход, регистрация, список модулей в боковой панели, полноценный
DevVault, DevPulse (сервисы и ошибки), AppDock (серверы и деплои) и SafeBox
(бэкапы и автоматические релизы).

Сборка фронтенда:

```bash
cd frontend
npm run build
```

`npm run build` выполняет `tsc --noEmit` и production-сборку Vite.

### 6. Windows: локальная установка без Docker

```powershell
powershell -ExecutionPolicy Bypass -File scripts/install-windows.ps1
```

Скрипт собирает frontend и backend, упаковывает `frontend/dist` в статику
`app`, устанавливает приложение в `%LOCALAPPDATA%\DeveloperEcosystem` и создаёт
ярлыки `Developer Ecosystem.lnk` на Рабочем столе и в меню Пуск.

Запуск через ярлык использует профиль `local`:

- H2 file database: `%USERPROFILE%\.developer-ecosystem\data`
- `spring.cache.type=simple`
- Redis и его автоконфигурация отключены

Приложение открывается на `http://localhost:8080`, SPA доступен без отдельного
frontend-сервера. Для сборки установщика нужны JDK 21, Maven и npm; пути можно
переопределить параметрами `-JdkHome`, `-MavenCmd`, `-InstallDir`.

Основные переменные окружения:

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/developer_ecosystem` |
| `DB_USERNAME` | Пользователь БД | `devecosystem` |
| `DB_PASSWORD` | Пароль БД | `devecosystem` |
| `JWT_SECRET` | Секрет подписи JWT | development-only значение |
| `JWT_EXPIRATION` | Время жизни токена | `1h` |
| `REDIS_HOST` | Хост Redis | `localhost` |
| `REDIS_PORT` | Порт Redis | `6379` |
| `ECOSYSTEM_REDIS_ENABLED` | Использовать Redis для rate limiting | `true` |
| `ECOSYSTEM_DEVPULSE_INGEST_RATE_LIMIT_PER_MINUTE` | Лимит ingest на сервис | `60` |
| `SERVER_PORT` | Порт приложения | `8080` |

Для окружений, отличных от локального, обязательно задайте собственный
`JWT_SECRET`.

## Swagger UI

После запуска приложения:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

В Swagger UI нажмите **Authorize** и вставьте JWT, полученный через
`POST /api/v1/auth/login`.

## Документация модулей

- `docs/core.md`
- `docs/devvault.md`
- `docs/devpulse.md`
- `docs/appdock.md`
- `docs/safebox.md`
- `docs/devpulse-sdk.md`
- `docs/shared.md`
