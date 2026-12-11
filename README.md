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

## Стек

- Java 21
- Spring Boot 3.x
- Spring Security + JWT (`jjwt`)
- Spring Data JPA + PostgreSQL
- Flyway
- H2 (только тесты)
- springdoc-openapi / Swagger UI
- JUnit 5, Mockito, ArchUnit
- Docker Compose

## Запуск

### Требования

- JDK 21
- Maven 3.9+
- Docker с Docker Compose

### 1. Инфраструктура

```bash
docker compose up -d
```

Поднимаются PostgreSQL 17 и Redis 7. Приложение использует PostgreSQL; Redis
подготовлен для следующих модулей.

Параметры по умолчанию совпадают с `application.yml`:

- база: `developer_ecosystem`
- пользователь: `devecosystem`
- пароль: `devecosystem`
- порт: `5432`

### 2. Тесты

```bash
mvn clean test
```

Тестам не нужен Docker: используется профиль `test` и H2 в режиме PostgreSQL.

### 3. Приложение

```bash
mvn clean package
java -jar app/target/app-0.1.0-SNAPSHOT.jar
```

Приложение будет доступно на `http://localhost:8080`.

Основные переменные окружения:

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `DB_URL` | JDBC URL PostgreSQL | `jdbc:postgresql://localhost:5432/developer_ecosystem` |
| `DB_USERNAME` | Пользователь БД | `devecosystem` |
| `DB_PASSWORD` | Пароль БД | `devecosystem` |
| `JWT_SECRET` | Секрет подписи JWT | development-only значение |
| `JWT_EXPIRATION` | Время жизни токена | `1h` |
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
- `docs/shared.md`
