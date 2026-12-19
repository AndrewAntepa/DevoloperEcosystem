package com.developerecosystem.devpulse.sdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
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

        client = clientBuilder().build();
    }

    @AfterEach
    void stopServer() {
        if (client != null) {
            client.close();
        }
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
    void reportErrorSafelyReturnsTrueOnSuccessAndFalseOnServerError() {
        assertThat(client.reportErrorSafely(ErrorLevel.DEBUG, "safe", null)).isTrue();

        responseStatus.set(500);
        assertThat(client.reportErrorSafely(ErrorLevel.FATAL, "safe", null)).isFalse();
        assertThat(client.reportErrorSafely(ErrorLevel.ERROR, new IllegalStateException("boom")))
                .isFalse();
    }

    @Test
    void failSilentlySuppressesDeliveryAndHttpErrors() {
        DevPulseClient silentClient = clientBuilder().failSilently(true).build();
        try {
            responseStatus.set(500);
            assertThatCode(() -> silentClient.reportError(ErrorLevel.ERROR, "boom", null))
                    .doesNotThrowAnyException();
            assertThatCode(() -> silentClient.reportErrorAsync(ErrorLevel.ERROR, "boom", null)
                            .get(5, TimeUnit.SECONDS))
                    .doesNotThrowAnyException();
        } finally {
            silentClient.close();
        }
    }

    @Test
    void timedOutRequestFailsWithinConfiguredTimeout() throws IOException {
        CountDownLatch release = new CountDownLatch(1);
        HttpServer slowServer = null;
        DevPulseClient slowClient = null;
        try {
            slowServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            slowServer.setExecutor(Executors.newCachedThreadPool());
            slowServer.createContext(INGEST_PATH, exchange -> {
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                exchange.sendResponseHeaders(201, -1);
                exchange.close();
            });
            slowServer.start();

            slowClient = DevPulseClient.builder()
                    .baseUrl("http://localhost:" + slowServer.getAddress().getPort())
                    .apiKey("secret-key")
                    .timeout(Duration.ofMillis(200))
                    .build();

            long startedAt = System.nanoTime();
            DevPulseClient finalSlowClient = slowClient;
            assertThatThrownBy(() -> finalSlowClient.reportError(ErrorLevel.ERROR, "timeout", null))
                    .isInstanceOf(DevPulseException.class);
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
            assertThat(elapsedMillis).isLessThan(3000);

            assertThat(slowClient.reportErrorSafely(ErrorLevel.ERROR, "timeout", null)).isFalse();
        } finally {
            release.countDown();
            if (slowClient != null) {
                slowClient.close();
            }
            if (slowServer != null) {
                slowServer.stop(0);
            }
        }
    }

    @Test
    void unavailableServerDoesNotThrowInSafeOrSilentModes() throws IOException {
        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }

        DevPulseClient unavailableClient = DevPulseClient.builder()
                .baseUrl("http://localhost:" + unusedPort)
                .apiKey("secret-key")
                .timeout(Duration.ofMillis(500))
                .build();
        DevPulseClient silentClient = DevPulseClient.builder()
                .baseUrl("http://localhost:" + unusedPort)
                .apiKey("secret-key")
                .timeout(Duration.ofMillis(500))
                .failSilently(true)
                .build();
        try {
            assertThatThrownBy(() -> unavailableClient.reportError(ErrorLevel.ERROR, "down", null))
                    .isInstanceOf(DevPulseException.class);
            assertThat(unavailableClient.reportErrorSafely(ErrorLevel.ERROR, "down", null))
                    .isFalse();
            assertThatCode(() -> silentClient.reportError(ErrorLevel.ERROR, "down", null))
                    .doesNotThrowAnyException();
        } finally {
            unavailableClient.close();
            silentClient.close();
        }
    }

    @Test
    void reportErrorAsyncDoesNotBlockCallingThread() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        HttpServer slowServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        slowServer.setExecutor(Executors.newCachedThreadPool());
        slowServer.createContext(INGEST_PATH, exchange -> {
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(201, -1);
            exchange.close();
        });
        slowServer.start();

        DevPulseClient asyncClient = DevPulseClient.builder()
                .baseUrl("http://localhost:" + slowServer.getAddress().getPort())
                .apiKey("secret-key")
                .timeout(Duration.ofSeconds(5))
                .build();
        try {
            long startedAt = System.nanoTime();
            CompletableFuture<Void> future = asyncClient.reportErrorAsync(
                    ErrorLevel.INFO,
                    "non-blocking",
                    null
            );
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
            assertThat(elapsedMillis).isLessThan(1000);

            release.countDown();
            assertThatCode(() -> future.get(5, TimeUnit.SECONDS)).doesNotThrowAnyException();
        } finally {
            release.countDown();
            asyncClient.close();
            slowServer.stop(0);
        }
    }

    @Test
    void closeReleasesManagedExecutorAndRejectsFurtherReports() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        DevPulseClient managedClient = clientBuilder().executor(executor).build();
        assertThat(managedClient).isInstanceOf(AutoCloseable.class);

        managedClient.close();
        managedClient.close();

        assertThat(executor.isShutdown()).isTrue();
        assertThatThrownBy(() -> managedClient.reportError(ErrorLevel.ERROR, "after close", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("closed");
        assertThat(managedClient.reportErrorSafely(ErrorLevel.ERROR, "after close", null)).isFalse();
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

    private DevPulseClient.Builder clientBuilder() {
        return DevPulseClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .apiKey("secret-key")
                .timeout(Duration.ofSeconds(5));
    }
}
