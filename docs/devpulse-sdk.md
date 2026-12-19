# DevPulse SDK

Лёгкий Java 21 SDK для отправки ошибок в DevPulse. Использует только
`java.net.http.HttpClient` и стандартную библиотеку, без Spring и JPA.

## Подключение

```xml
<dependency>
    <groupId>com.developerecosystem</groupId>
    <artifactId>devpulse-sdk</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

SDK не входит в runtime приложения и подключается в клиентские сервисы отдельно.

## Использование

```java
import com.developerecosystem.devpulse.sdk.DevPulseClient;
import com.developerecosystem.devpulse.sdk.ErrorLevel;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

try (DevPulseClient client = DevPulseClient.builder()
        .baseUrl("http://localhost:8080")
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(5))
        .failSilently(true) // optional safe mode
        .build()) {

    client.reportError(ErrorLevel.ERROR, "Database unavailable", stackTrace);
    client.reportError(ErrorLevel.CRITICAL, throwable);

    CompletableFuture<Void> future = client.reportErrorAsync(
            ErrorLevel.WARN,
            "Slow request",
            stackTrace
    );

    boolean delivered = client.reportErrorSafely(
            ErrorLevel.ERROR,
            "Best-effort error",
            stackTrace
    );
}
```

Метод `reportError(ErrorLevel, Throwable)` сам извлекает `message` и stack trace
из исключения. `DevPulseClient` реализует `AutoCloseable`: `close()` идемпотентно
останавливает executor и запрещает дальнейшие отправки. Переданный в Builder
`ExecutorService` считается управляемым клиентом и закрывается вместе с ним;
если executor не передан, SDK создаёт собственный daemon-executor.

## Поведение

- `POST {baseUrl}/api/v1/devpulse/ingest/errors`
- заголовки: `X-API-Key` и `Content-Type: application/json`
- `2xx` — успешная отправка;
- `429` — `DevPulseRateLimitException`;
- остальные ошибки и сетевые сбои — `DevPulseException` (таймаут задаётся
  `timeout(...)` и действует и на connect, и на запрос);
- `reportErrorAsync(...)` не блокирует вызывающий поток;
- `reportErrorSafely(...)` никогда не бросает исключение и возвращает `true`
  только при успешной доставке;
- `failSilently(true)` подавляет ошибки доставки в `reportError` и
  `reportErrorAsync`.

`ErrorLevel`: `DEBUG`, `INFO`, `WARN`, `ERROR`, `CRITICAL`, `FATAL`.

Опциональный `Executor` можно передать в Builder:

```java
DevPulseClient client = DevPulseClient.builder()
        .baseUrl("http://localhost:8080")
        .apiKey(apiKey)
        .executor(executor)
        .build();
```
