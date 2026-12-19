# Security

Документ описывает фактически реализованные механизмы безопасности. Это не
заявление о соответствии какому-либо стандарту сертификации.

## JWT и production-секреты

- Подпись и проверка токенов — **HS256** (`JwtTokenProvider` явно указывает
  `Jwts.SIG.HS256` и отклоняет токены с другим `alg`).
- Проверяются подпись, `exp`, `iat`, `sub`, `email`, `role`; просроченные,
  поддельные, malformed и `alg=none` токены отклоняются с `401` в формате
  `ProblemDetail`.
- Аутентификация stateless: `JwtAuthenticationFilter` после проверки токена
  загружает пользователя из БД по `userId` и берёт роль из БД (роль из claim не
  является источником прав).
- `core.jwt.secret` обязан быть не короче 32 байт. В профиле `prod`
  `JwtSecretValidator` падает при старте, если секрет пустой, короткий,
  содержит `change-me` или равен dev-значению по умолчанию.
- `application-prod.yml` требует `JWT_SECRET` из окружения (без дефолта), как и
  `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`,
  `CORS_ALLOWED_ORIGINS`.

## Роли и права

- Роли: `USER` и `ADMIN`. Регистрация всегда создаёт `USER`; повышение роли
  через API отсутствует.
- Method security включена (`@EnableMethodSecurity`). Публичные эндпоинты:
  `/api/v1/auth/register`, `/api/v1/auth/login`,
  `/api/v1/devpulse/ingest/errors` (аутентификация по `X-API-Key`), статика SPA,
  `/error`, Swagger UI/OpenAPI (в dev; в prod отключены по умолчанию).
- `/actuator/health` и `/actuator/health/**` публичны; остальные
  `/actuator/**`, включая `/actuator/info`, требуют `ROLE_ADMIN`. `health`
  показывает детали только авторизованным (`show-details=when_authorized`).
- `GET /api/v1/core/modules` — read-only статус модулей, осознанно доступен
  любому аутентифицированному пользователю (включая `USER`) для отображения
  боковой панели UI. Административные эндпоинты не реализованы; новые должны
  объявлять `@PreAuthorize("hasRole('ADMIN')")`.

## Защита от IDOR и владение данными

- `ownerId` всегда берётся из JWT (`Authentication.getName()`), никогда из тела
  запроса. Все списки и чтения фильтруются по `ownerId`; обращение к чужому
  ресурсу возвращает `404 Not Found`, а не `403` с раскрытием существования.
- Реализовано: проекты DevVault, заметки (проверка владельца проекта и
  `findByIdAndOwnerIdAndProjectId`), сервисы и ошибки/группы/статистика DevPulse,
  серверы и деплои AppDock, бэкапы/релизы/PatchNote SafeBox.
- `shared.project.ProjectAccessApi` реализуется DevVault и используется
  DevPulse/AppDock/SafeBox при создании сущностей с логическим `projectId`:
  чужой или недоступный проект отклоняется с `404`. Если DevVault отключён,
  передавать `projectId` нельзя.
- AppDock проверяет владение `serverId` и `previousDeploymentId`. SafeBox
  проверяет владение `projectId`, `backupId` и `releaseId` при создании релиза и
  обновлении PatchNote. Мониторинговая сводка DevPulse считается owner-scoped.

## DevPulse API-ключи и rate limiting

- Ключ генерируется `SecureRandom` (32 байта, URL-safe Base64 без padding) и
  показывается один раз при создании/ротации.
- В БД хранится только SHA-256 hex-хеш (`api_key_hash`, уникальный индекс);
  сравнение выполняется constant-time через `MessageDigest.isEqual`
  (`ApiKeyManager.matches`).
- `POST /api/v1/devpulse/services/{id}/rotate-key` заменяет хеш и возвращает
  новый ключ один раз; `POST .../revoke-key` заменяет хеш на хеш невыданного
  случайного ключа, старый ключ сразу получает `401`. Оба эндпоинта проверяют
  владельца сервиса.
- Ingest ограничен по умолчанию 60 запросами в минуту на сервис
  (`ecosystem.devpulse.ingest-rate-limit-per-minute`), при превышении — `429
  ProblemDetail`. При `ecosystem.redis.enabled=true` счётчик хранится в Redis,
  иначе используется in-memory limiter. Rate limiting логина/регистрации не
  реализован (см. `ROADMAP.md`).

## Изоляция БД, Redis и секретов

- Каждый модуль работает только со своей схемой PostgreSQL; cross-module SQL и
  FK отсутствуют и проверяются архитектурными правилами/ревью.
- В dev `docker-compose.yml` порты PostgreSQL и Redis привязаны к `127.0.0.1`;
  в `docker-compose.prod.yml` порты БД/Redis вообще не публикуются, сервисы
  общаются во внутренней Docker-сети.
- Значения по умолчанию `DB_PASSWORD`/`JWT_SECRET` в `application.yml`
  предназначены только для локальной разработки; production-профиль не содержит
  дефолтных секретов. `.env` игнорируется Git, `.env.example` содержит только
  placeholders, `.dockerignore` исключает `.env*` из build context.
- Логи не содержат секретов: обработчик события деплоя логирует только
  `deploymentId`, ingest не логирует API key, ошибки API не возвращают stack
  trace/SQL/имена классов. В prod включён структурированный ECS-формат логов.
- HTTP-ограничения: 16 KB заголовки, 1 MB Tomcat form post, 2 MB swallow,
  10 MB multipart; поля `message`/`stackTrace` DevPulse ограничены 1000/10000
  символов.
- Docker-образы запускаются от non-root пользователей (backend — `ecosystem`,
  frontend — UID 101 в `nginx-unprivileged`), имеют встроенные `HEALTHCHECK`.
- TLS в production-заготовке терминируется Caddy (`deploy/Caddyfile`) с
  автоматическим сертификатом для `DOMAIN`; Caddy добавляет HSTS и базовые
  security-заголовки.
