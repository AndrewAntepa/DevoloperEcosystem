package com.developerecosystem.devpulse.sdk;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

public final class DevPulseClient {

    private static final String INGEST_PATH = "/api/v1/devpulse/ingest/errors";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient httpClient;
    private final URI ingestUri;
    private final String apiKey;
    private final Duration timeout;

    private DevPulseClient(Builder builder) {
        String normalizedBaseUrl = requireText(builder.baseUrl, "baseUrl");
        while (normalizedBaseUrl.endsWith("/")) {
            normalizedBaseUrl = normalizedBaseUrl.substring(0, normalizedBaseUrl.length() - 1);
        }

        URI baseUri = URI.create(normalizedBaseUrl);
        if (baseUri.getScheme() == null
                || (!baseUri.getScheme().equalsIgnoreCase("http")
                && !baseUri.getScheme().equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("baseUrl must use http or https");
        }

        this.apiKey = requireText(builder.apiKey, "apiKey");
        this.timeout = Objects.requireNonNull(builder.timeout, "timeout");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
        this.ingestUri = URI.create(normalizedBaseUrl + INGEST_PATH);

        HttpClient.Builder httpClientBuilder = HttpClient.newBuilder().connectTimeout(timeout);
        if (builder.executor != null) {
            httpClientBuilder.executor(builder.executor);
        }
        this.httpClient = httpClientBuilder.build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public void reportError(ErrorLevel level, String message, String stackTrace) {
        try {
            reportErrorAsync(level, message, stackTrace).join();
        } catch (CompletionException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new DevPulseException("Failed to report error to DevPulse", cause);
        }
    }

    public void reportError(ErrorLevel level, Throwable throwable) {
        Objects.requireNonNull(throwable, "throwable");

        String message = throwable.getMessage();
        if (message == null || message.isBlank()) {
            message = throwable.getClass().getName();
        }

        StringWriter stackTrace = new StringWriter();
        PrintWriter writer = new PrintWriter(stackTrace);
        throwable.printStackTrace(writer);
        writer.flush();

        reportError(level, message, stackTrace.toString());
    }

    public CompletableFuture<Void> reportErrorAsync(
            ErrorLevel level,
            String message,
            String stackTrace
    ) {
        Objects.requireNonNull(level, "level");
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }

        HttpRequest request = HttpRequest.newBuilder(ingestUri)
                .timeout(timeout)
                .header("X-API-Key", apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        jsonBody(level, message, stackTrace),
                        StandardCharsets.UTF_8
                ))
                .build();

        return httpClient
                .sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .handle((response, failure) -> {
                    if (failure != null) {
                        Throwable cause = failure instanceof CompletionException
                                && failure.getCause() != null
                                ? failure.getCause()
                                : failure;
                        throw new DevPulseException("Failed to report error to DevPulse", cause);
                    }

                    validateResponse(response);
                    return null;
                });
    }

    private static void validateResponse(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status == 429) {
            throw new DevPulseRateLimitException("DevPulse ingest rate limit exceeded (HTTP 429)");
        }
        if (status < 200 || status >= 300) {
            String body = response.body() == null ? "" : response.body();
            if (body.length() > 500) {
                body = body.substring(0, 500) + "...";
            }
            throw new DevPulseException(
                    "DevPulse request failed with HTTP " + status
                            + (body.isBlank() ? "" : ": " + body)
            );
        }
    }

    private static String jsonBody(ErrorLevel level, String message, String stackTrace) {
        return "{\"level\":\"" + level.name() + "\","
                + "\"message\":" + quote(message) + ","
                + "\"stackTrace\":" + (stackTrace == null ? "null" : quote(stackTrace))
                + "}";
    }

    private static String quote(String value) {
        StringBuilder result = new StringBuilder(value.length() + 2);
        result.append('"');

        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (character < 0x20) {
                        result.append(String.format("\\u%04x", (int) character));
                    } else {
                        result.append(character);
                    }
                }
            }
        }

        return result.append('"').toString();
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    public static final class Builder {

        private String baseUrl;
        private String apiKey;
        private Duration timeout = DEFAULT_TIMEOUT;
        private Executor executor;

        private Builder() {
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder executor(Executor executor) {
            this.executor = executor;
            return this;
        }

        public DevPulseClient build() {
            return new DevPulseClient(this);
        }
    }
}
