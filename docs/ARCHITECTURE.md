# Architecture

Developer Ecosystem — модульный монолит (modular monolith) в одном Maven
multi-module репозитории. Модули собраны в одном Spring Boot приложении `app`,
но изолированы по пакетам, схемам PostgreSQL, публичным контрактам и событиям.
Отдельные микросервисы, брокер сообщений и распределённые транзакции сейчас не
используются.

## Модули и границы

Текстовая схема:

```text
app (Spring Boot entry point, security, actuator, OpenAPI, Flyway запуск схем)
├── core        core       пользователи, JWT, роли USER/ADMIN, реестр модулей
├── devvault    devvault   проекты, заметки/документация/ADR
├── devpulse    devpulse   сервисы, ошибки, fingerprint, группы, статистика
├── appdock     appdock    серверы, деплои, логи, порт DeploymentExecutor
├── safebox     safebox    бэкапы, релизы, PatchNote
├── shared      —          события, ProjectAccessApi, PageQuery
└── devpulse-sdk —         внешний Java 21 SDK (не входит в runtime app)
```

### Четыре слоя внутри каждого бизнес-модуля

| Слой | Ответственность | Примеры |
|---|---|---|
| `api` | REST-контроллеры, request/response DTO, публичные контракты модуля | `ProjectController`, `ProjectResponse`, `MonitoringSummaryApi`, `DeploymentController` |
| `application` | Use-cases, оркестрация, транзакционные границы, порты | `ProjectService`, `MonitoredServiceService`, `DeploymentService`, `DeploymentExecutor`, `ReleaseService` |
| `domain` | Доменные записи/enum'ы, бизнес-правила, интерфейсы репозиториев | `Project`, `ProjectNote`, `ErrorEvent`, `ErrorFingerprint`, `Release`, `Deployment` |
| `infrastructure` | JPA-сущности и адаптеры, внешние реализации портов, Flyway-миграции | `ProjectJpaEntity`, `ErrorEventRepositoryAdapter`, `MetadataOnlyDeploymentExecutor`, `V3__*.sql` |

`core` и `shared` имеют собственные упрощённые структуры: `core` — `api`,
`application`, `domain`, `infrastructure`; `shared` — чистые Java-типы без
Spring/JPA.

### Изоляция данных

- Одна база PostgreSQL, но **отдельная схема на модуль**: `core`, `devvault`,
  `devpulse`, `appdock`, `safebox`.
- Внешние ключи и SQL-запросы между схемами запрещены. Ссылки между модулями —
  логические UUID (`ownerId`, `projectId`, `serverId`, `deploymentId`).
- Внутри одной схемы FK допустимы: `devvault.project_notes -> projects`
  (`ON DELETE CASCADE`), `appdock.deployments -> servers`, `devpulse.error_events
  -> monitored_services`, `safebox.releases -> backups`.
- Flyway-история изолирована по схемам; `DatabaseMigrationConfig` запускает
  миграции только включённых модулей. Существующие миграции не изменяются,
  изменения оформляются новыми `V2__*.sql`, `V3__*.sql`.
- Feature toggles `ecosystem.modules.<name>.enabled=false` отключают контроллеры,
  сервисы, репозитории, слушатели и миграции модуля, не ломая старт остальных.

### Правила ArchUnit (`app/src/test/java/.../ArchitectureTest.java`)

1. Модули могут обращаться к другому модулю только через его пакет `api` или
   через `shared`; импорт `application`/`domain`/`infrastructure` чужого модуля
   запрещён.
2. Граф модулей свободен от циклов (`slices().beFreeOfCycles()`).
3. Все JPA `@Entity` находятся в `..infrastructure..`; `api` и `shared` не
   содержат и не используют JPA-сущности.
4. `shared` не зависит от Spring, Jakarta Persistence, `core` и бизнес-модулей.
5. `domain` не зависит от Spring, Jakarta Persistence, `api` и `infrastructure`.

Текущие легальные зависимости между модулями:

- `devvault` зависит от `devpulse.api.MonitoringSummaryApi` (опционально через
  `Optional`) для блока `monitoring` в overview проекта;
- `devvault` реализует `shared.project.ProjectAccessApi`, чтобы другие модули
  проверяли владение логическим `projectId` без доступа к internals DevVault;
- `devpulse`, `appdock`, `safebox` используют `shared` (`PageQuery`,
  `ProjectAccessApi`, событие).
- `app` собирает все модули и содержит точку входа, security-конфигурацию по
  пакетам `core`, OpenAPI и интеграционные тесты.

## Событийная модель AppDock -> SafeBox

1. `DeploymentService.create` проверяет владение сервером, проектом и (если
   указан) `previousDeploymentId`, затем передаёт деплой в порт
   `DeploymentExecutor`. Дефолтная `MetadataOnlyDeploymentExecutor` не выполняет
   shell/SSH-команды, а сохраняет метаданные и лог (явный `logOutput` или
   сгенерированную строку).
2. Событие `DeploymentCompletedEvent` публикуется **только** для деплоя со
   статусом `SUCCESS` — защита продублирована в `DeploymentService` и
   `SpringDeploymentEventPublisher`.
3. `SafeBox` слушает событие через
   `@TransactionalEventListener(phase = AFTER_COMMIT)`: откат транзакции деплоя
   не создаёт релиз.
4. `ReleaseService.registerFromDeployment` работает в
   `@Transactional(propagation = REQUIRES_NEW)` и идемпотентен по
   `deploymentId` (проверка `existsByDeploymentId` + уникальный constraint БД).
5. Ошибки слушателя перехватываются, логируются (только `deploymentId`) и не
   ломают деплой.

`DeploymentExecutor` — чистый порт в `appdock.application.deployment`; будущий
SSH/agent-исполнитель (ServerPilot) сможет заменить bean без изменения
бизнес-логики `DeploymentService`. Сейчас реальное удалённое выполнение команд
не реализовано.

## Транзакции, запросы и надёжность

- `@Transactional` на write-сервисах, `@Transactional(readOnly = true)` на
  чтении; `registerFromDeployment` — `REQUIRES_NEW`.
- JPA-сущности плоские, без ленивых связей и N+1; агрегаты считаются запросами
  (`countByLevel`, `countDistinctFingerprints`) и группировкой в БД.
- Индексы под владельца, проект/сервис/сервер и сортировки добавлены
  миграциями `V2__add_indexes.sql`; `V3` добавил fingerprint-индекс DevPulse и
  индекс `previous_deployment_id` AppDock.
- Пагинация списков: `PageQuery` (default `page=0`, `size=20`, max `100`),
  формат ответа — JSON-массив (обратная совместимость фронтенда).
- HikariCP настроен явно: `maximum-pool-size=10`, `minimum-idle=2`,
  `connection-timeout=30s`, `idle-timeout=10m`, `max-lifetime=30m`.
- Ошибки API — RFC 7807 `ProblemDetail` без stack trace и внутренних деталей;
  необработанные исключения логируются на сервере и возвращают generic 500.

## Готовность к выделению в микросервисы

**Что уже готово:**

- изоляция по схемам PostgreSQL и отсутствие cross-module FK/SQL;
- публичные контракты (`devpulse.api.MonitoringSummaryApi`,
  `shared.project.ProjectAccessApi`, `shared.pagination.PageQuery`);
- событийная связность `AppDock -> SafeBox` через `shared` событие;
- feature toggles и независимый запуск модулей без поломки контекста;
- архитектурные тесты границ и циклов.

**Что нужно сделать до реального extraction (честные ограничения):**

- заменить in-process Spring events на transactional outbox + брокер
  (Kafka/RabbitMQ) для надёжной доставки между процессами;
- заменить синхронный `ProjectAccessApi` на межсервисный вызов/кэш или
  локальную проекцию (сейчас при отключённом `devvault` создание сущностей с
  `projectId` отклоняется);
- вынести общую безопасность/JWT-конфигурацию в отдельный gateway или
  библиотеку и определить межсервисную аутентификацию;
- разделить БД на отдельные экземпляры/кластеры и настроить миграции и backup
  независимо для каждого сервиса;
- заменить `ModuleRegistryService` (централизованный список в `core`) на
  discovery/конфигурацию развёртывания;
- пагинацию/контракты списков унифицировать, если формат ответа станет
  `page/size`-обёрткой (сейчас сохранён массив);
- для AppDock добавить реальный исполнитель деплоя и очередь заданий, для
  SafeBox — реальное выполнение бэкапов/restore.
