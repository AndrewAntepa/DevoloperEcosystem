package com.developerecosystem.devpulse.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.developerecosystem.devpulse.application.cache.MonitoringSummaryCacheEvictor;
import com.developerecosystem.devpulse.application.security.ApiKeyManager;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ErrorIngestionServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID SERVICE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String API_KEY = "plain-api-key";
    private static final String API_KEY_HASH = "api-key-hash";
    private static final Instant OCCURRED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private MonitoredServiceRepository serviceRepository;

    @Mock
    private ErrorEventRepository errorEventRepository;

    @Mock
    private ApiKeyManager apiKeyManager;

    @Mock
    private IngestRateLimiter rateLimiter;

    @Mock
    private MonitoringSummaryCacheEvictor cacheEvictor;

    @InjectMocks
    private ErrorIngestionService errorIngestionService;

    @Test
    void ingestValidatesApiKeyChecksRateLimitAndStoresEvent() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(true);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(PROJECT_ID)));
        given(errorEventRepository.save(any(ErrorEvent.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        ErrorEvent event = errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "  Database unavailable  ",
                "stack trace",
                OCCURRED_AT
        );

        assertThat(event.serviceId()).isEqualTo(SERVICE_ID);
        assertThat(event.level()).isEqualTo(ErrorLevel.ERROR);
        assertThat(event.message()).isEqualTo("Database unavailable");
        assertThat(event.stackTrace()).isEqualTo("stack trace");
        assertThat(event.fingerprint()).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(event.occurredAt()).isEqualTo(OCCURRED_AT);
        then(rateLimiter).should().checkAllowed(SERVICE_ID);
        then(cacheEvictor).should().evict(OWNER_ID, PROJECT_ID);
    }

    @Test
    void ingestComputesStableFingerprintForRepeatedErrors() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(true);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(PROJECT_ID)));
        given(errorEventRepository.save(any(ErrorEvent.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        ErrorEvent first = errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Database   unavailable",
                "java.sql.SQLException: down\nat A.b(A.java:1)",
                OCCURRED_AT
        );
        ErrorEvent second = errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Database unavailable",
                "java.sql.SQLException: down\nat C.d(C.java:9)",
                OCCURRED_AT
        );

        assertThat(first.fingerprint()).isEqualTo(second.fingerprint());
    }

    @Test
    void ingestUsesCurrentTimeWhenOccurredAtIsMissing() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(true);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(PROJECT_ID)));
        given(errorEventRepository.save(any(ErrorEvent.class)))
                .willAnswer(invocation -> invocation.getArgument(0));
        Instant before = Instant.now();

        ErrorEvent event = errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.FATAL,
                "Failure",
                null,
                null
        );

        assertThat(event.occurredAt()).isBetween(before, Instant.now());
    }

    @Test
    void ingestDoesNotEvictSummaryWhenServiceHasNoProject() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(true);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(null)));
        given(errorEventRepository.save(any(ErrorEvent.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Failure",
                null,
                OCCURRED_AT
        );

        then(rateLimiter).should().checkAllowed(SERVICE_ID);
        then(cacheEvictor).shouldHaveNoInteractions();
    }

    @Test
    void ingestRejectsRequestsAboveRateLimitBeforeStoringEvent() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(true);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(PROJECT_ID)));
        willThrow(new IngestRateLimitExceededException(2))
                .given(rateLimiter).checkAllowed(SERVICE_ID);

        assertThatThrownBy(() -> errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Failure",
                null,
                OCCURRED_AT
        )).isInstanceOf(IngestRateLimitExceededException.class);

        then(errorEventRepository).shouldHaveNoInteractions();
        then(cacheEvictor).shouldHaveNoInteractions();
    }

    @Test
    void ingestRejectsUnknownApiKey() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH)).willReturn(Optional.empty());

        assertThatThrownBy(() -> errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Failure",
                null,
                OCCURRED_AT
        )).isInstanceOf(InvalidApiKeyException.class);

        then(rateLimiter).shouldHaveNoInteractions();
        then(errorEventRepository).shouldHaveNoInteractions();
        then(cacheEvictor).shouldHaveNoInteractions();
    }

    @Test
    void ingestRejectsMismatchedHashFromConstantTimeComparison() {
        given(apiKeyManager.hash(API_KEY)).willReturn(API_KEY_HASH);
        given(serviceRepository.findByApiKeyHash(API_KEY_HASH))
                .willReturn(Optional.of(service(PROJECT_ID)));
        given(apiKeyManager.matches(API_KEY, API_KEY_HASH)).willReturn(false);

        assertThatThrownBy(() -> errorIngestionService.ingest(
                API_KEY,
                ErrorLevel.ERROR,
                "Failure",
                null,
                OCCURRED_AT
        )).isInstanceOf(InvalidApiKeyException.class);

        then(rateLimiter).shouldHaveNoInteractions();
        then(errorEventRepository).shouldHaveNoInteractions();
    }

    @Test
    void ingestRejectsBlankApiKeyWithoutRepositoryLookup() {
        assertThatThrownBy(() -> errorIngestionService.ingest(
                "  ",
                ErrorLevel.ERROR,
                "Failure",
                null,
                OCCURRED_AT
        )).isInstanceOf(InvalidApiKeyException.class);

        then(apiKeyManager).shouldHaveNoInteractions();
        then(serviceRepository).shouldHaveNoInteractions();
        then(rateLimiter).shouldHaveNoInteractions();
        then(cacheEvictor).shouldHaveNoInteractions();
    }

    private static MonitoredService service(UUID projectId) {
        return new MonitoredService(
                SERVICE_ID,
                OWNER_ID,
                projectId,
                "API",
                API_KEY_HASH,
                OCCURRED_AT
        );
    }
}
