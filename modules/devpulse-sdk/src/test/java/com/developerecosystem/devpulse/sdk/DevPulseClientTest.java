package com.developerecosystem.devpulse.sdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DevPulseClientTest {

    private static final String INGEST_PATH = "/api/v1/devpulse/ingest/errors";

    private final AtomicReference<String> method = new AtomicReference<>();
    private final AtomicReference<String> apiKey = new AtomicReference<>();
    private final AtomicReference<String> contentType = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicInteger requests = new AtomicInteger();
    private final AtomicInteger responseStatus = new AtomicInteger(201);

    private HttpServer server;
    private DevPulseClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext(INGEST_PATH, exchange -> {
            method.set(exchange.getRequestMethod());
            apiKey.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            requests.incrementAndGet();
            exchange.sendResponseHeaders(responseStatus.get(), -1);
            exchange.close();
        });
        server.start();

        client = DevPulseClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .apiKey("secret-key")
                .timeout(Duration.ofSeconds(5))
                .build();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void reportErrorSendsPostWithApiKeyAndJsonBody() {
        client.reportError(
                ErrorLevel.ERROR,
                "boom \"quoted\"\nline",
                "at A.b(A.java:1)"
        );

        assertThat(method).hasValue("POST");
        assertThat(apiKey).hasValue("secret-key");
        assertThat(contentType.get()).startsWith("application/json");
        assertThat(body).hasValue(
                "{\"level\":\"ERROR\",\"message\":\"boom \\\"quoted\\\"\\nline\","
                        + "\"stackTrace\":\"at A.b(A.java:1)\"}"
        );
        assertThat(requests).hasValue(1);
    }

    @Test
    void reportErrorWithThrowableExtractsMessageAndStackTrace() {
        client.reportError(ErrorLevel.CRITICAL, new IllegalStateException("boom"));

        assertThat(body.get()).contains("\"level\":\"CRITICAL\"");
        assertThat(body.get()).contains("\"message\":\"boom\"");
        assertThat(body.get()).contains("\"stackTrace\":\"java.lang.IllegalStateException: boom");
        assertThat(requests).hasValue(1);
    }

    @Test
    void reportErrorThrowsRateLimitExceptionOn429() {
        responseStatus.set(429);

        assertThatThrownBy(() -> client.reportError(ErrorLevel.ERROR, "boom", null))
                .isInstanceOf(DevPulseRateLimitException.class);
    }

    @Test
    void reportErrorThrowsDevPulseExceptionOnServerError() {
        responseStatus.set(500);

        assertThatThrownBy(() -> client.reportError(ErrorLevel.ERROR, "boom", null))
                .isInstanceOf(DevPulseException.class)
                .isNotInstanceOf(DevPulseRateLimitException.class);
    }

    @Test
    void reportErrorAsyncCompletesSuccessfully() throws Exception {
        responseStatus.set(202);

        CompletableFuture<Void> future = client.reportErrorAsync(ErrorLevel.INFO, "async", null);

        assertThatCode(() -> future.get(5, TimeUnit.SECONDS)).doesNotThrowAnyException();
        assertThat(requests).hasValue(1);
    }

    @Test
    void reportErrorAsyncCompletesExceptionallyOnRateLimit() {
        responseStatus.set(429);

        CompletableFuture<Void> future = client.reportErrorAsync(ErrorLevel.WARN, "async", null);

        assertThatThrownBy(() -> future.get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class)
                .hasCauseInstanceOf(DevPulseRateLimitException.class);
    }

    @Test
    void builderRequiresBaseUrlAndApiKey() {
        assertThatThrownBy(() -> DevPulseClient.builder().apiKey("key").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("baseUrl");

        assertThatThrownBy(() -> DevPulseClient.builder().baseUrl("http://localhost").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("apiKey");
    }
}
