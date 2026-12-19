package com.developerecosystem.devpulse.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.developerecosystem.devpulse.application.security.ApiKeyManager;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.error.ErrorGroup;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import com.developerecosystem.devpulse.domain.error.ErrorStats;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonitoredServiceServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID SERVICE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private MonitoredServiceRepository serviceRepository;

    @Mock
    private ErrorEventRepository errorEventRepository;

    @Mock
    private ApiKeyManager apiKeyManager;

    @Mock
    private ProjectAccessApi projectAccessApi;

    private MonitoredServiceService monitoredServiceService;

    @BeforeEach
    void setUp() {
        monitoredServiceService = new MonitoredServiceService(
                serviceRepository,
                errorEventRepository,
                apiKeyManager,
                Optional.of(projectAccessApi)
        );
    }

    @Test
    void createServiceStoresHashAndReturnsPlainApiKeyOnce() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(apiKeyManager.generate()).willReturn("plain-api-key");
        given(apiKeyManager.hash("plain-api-key")).willReturn("api-key-hash");
        given(serviceRepository.save(any(MonitoredService.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        CreatedService created = monitoredServiceService.createService(
                OWNER_ID,
                PROJECT_ID,
                "  Production API  "
        );

        assertThat(created.apiKey()).isEqualTo("plain-api-key");
        assertThat(created.service().id()).isNotNull();
        assertThat(created.service().ownerId()).isEqualTo(OWNER_ID);
        assertThat(created.service().projectId()).isEqualTo(PROJECT_ID);
        assertThat(created.service().name()).isEqualTo("Production API");
        assertThat(created.service().apiKeyHash()).isEqualTo("api-key-hash");
        assertThat(created.service().apiKeyHash()).isNotEqualTo(created.apiKey());
    }

    @Test
    void createServiceRejectsProjectOwnedByAnotherUser() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(false);

        assertThatThrownBy(() -> monitoredServiceService.createService(
                OWNER_ID,
                PROJECT_ID,
                "Production API"
        )).isInstanceOf(InvalidProjectReferenceException.class);

        then(serviceRepository).should(never()).save(any());
    }

    @Test
    void rotateKeyReplacesHashAndReturnsNewKey() {
        MonitoredService existing = service("API");
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OWNER_ID))
                .willReturn(Optional.of(existing));
        given(apiKeyManager.generate()).willReturn("new-plain-key");
        given(apiKeyManager.hash("new-plain-key")).willReturn("new-hash");
        given(serviceRepository.save(any(MonitoredService.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        CreatedService rotated = monitoredServiceService.rotateKey(OWNER_ID, SERVICE_ID);

        assertThat(rotated.apiKey()).isEqualTo("new-plain-key");
        assertThat(rotated.service().apiKeyHash()).isEqualTo("new-hash");
        assertThat(rotated.service().id()).isEqualTo(SERVICE_ID);
    }

    @Test
    void revokeKeyReplacesHashWithUnrevealedKey() {
        MonitoredService existing = service("API");
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OWNER_ID))
                .willReturn(Optional.of(existing));
        given(apiKeyManager.generate()).willReturn("unrevealed-key");
        given(apiKeyManager.hash("unrevealed-key")).willReturn("revoked-hash");
        given(serviceRepository.save(any(MonitoredService.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        monitoredServiceService.revokeKey(OWNER_ID, SERVICE_ID);

        then(serviceRepository).should().save(
                org.mockito.ArgumentMatchers.argThat(saved -> "revoked-hash".equals(saved.apiKeyHash()))
        );
    }

    @Test
    void rotateKeyRejectsForeignService() {
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> monitoredServiceService.rotateKey(OTHER_OWNER_ID, SERVICE_ID))
                .isInstanceOf(ServiceNotFoundException.class);

        then(serviceRepository).should(never()).save(any());
    }

    @Test
    void revokeKeyRejectsForeignService() {
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> monitoredServiceService.revokeKey(OTHER_OWNER_ID, SERVICE_ID))
                .isInstanceOf(ServiceNotFoundException.class);

        then(serviceRepository).should(never()).save(any());
    }

    @Test
    void listServicesReturnsOnlyCurrentOwnerServices() {
        List<MonitoredService> services = List.of(service("First"), service("Second"));
        given(serviceRepository.findAllByOwnerId(OWNER_ID)).willReturn(services);

        assertThat(monitoredServiceService.listServices(OWNER_ID, null))
                .containsExactlyElementsOf(services);
    }

    @Test
    void listServicesFiltersByProjectIdForCurrentOwner() {
        List<MonitoredService> services = List.of(service("First"));
        given(serviceRepository.findAllByOwnerIdAndProjectId(OWNER_ID, PROJECT_ID))
                .willReturn(services);

        assertThat(monitoredServiceService.listServices(OWNER_ID, PROJECT_ID))
                .containsExactlyElementsOf(services);
    }

    @Test
    void listErrorsReturnsErrorsOfOwnedService() {
        MonitoredService service = service("API");
        List<ErrorEvent> errors = List.of(errorEvent());
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OWNER_ID))
                .willReturn(Optional.of(service));
        given(errorEventRepository.findLatestByServiceId(SERVICE_ID, MonitoredServiceService.ERROR_HISTORY_LIMIT))
                .willReturn(errors);

        assertThat(monitoredServiceService.listErrors(OWNER_ID, SERVICE_ID))
                .containsExactlyElementsOf(errors);
    }

    @Test
    void listErrorsAppliesLevelAndTimeWindowFiltersForOwnedService() {
        MonitoredService service = service("API");
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant to = Instant.parse("2026-01-02T00:00:00Z");
        List<ErrorEvent> errors = List.of(errorEvent());
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OWNER_ID))
                .willReturn(Optional.of(service));
        given(errorEventRepository.searchByServiceId(
                SERVICE_ID,
                ErrorLevel.ERROR,
                from,
                to,
                1,
                10
        )).willReturn(errors);

        assertThat(monitoredServiceService.listErrors(
                OWNER_ID,
                SERVICE_ID,
                ErrorLevel.ERROR,
                from,
                to,
                1,
                10
        )).containsExactlyElementsOf(errors);
    }

    @Test
    void errorGroupsAndStatsRequireServiceOwnership() {
        MonitoredService service = service("API");
        List<ErrorGroup> groups = List.of(new ErrorGroup(
                "fingerprint",
                ErrorLevel.ERROR,
                "Failure",
                2,
                CREATED_AT,
                CREATED_AT
        ));
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OWNER_ID))
                .willReturn(Optional.of(service));
        given(errorEventRepository.findErrorGroups(SERVICE_ID, null, null)).willReturn(groups);
        given(errorEventRepository.countByLevel(SERVICE_ID, null, null))
                .willReturn(java.util.Map.of(ErrorLevel.ERROR, 2L));
        given(errorEventRepository.countDistinctFingerprints(SERVICE_ID, null, null))
                .willReturn(1L);

        assertThat(monitoredServiceService.listErrorGroups(OWNER_ID, SERVICE_ID, null, null))
                .containsExactlyElementsOf(groups);
        ErrorStats stats = monitoredServiceService.getErrorStats(OWNER_ID, SERVICE_ID, null, null);
        assertThat(stats.totalErrors()).isEqualTo(2);
        assertThat(stats.uniqueGroups()).isEqualTo(1);
        assertThat(stats.countsByLevel()).containsEntry(ErrorLevel.ERROR, 2L);

        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());
        assertThatThrownBy(() -> monitoredServiceService.listErrorGroups(
                OTHER_OWNER_ID,
                SERVICE_ID,
                null,
                null
        )).isInstanceOf(ServiceNotFoundException.class);
        assertThatThrownBy(() -> monitoredServiceService.getErrorStats(
                OTHER_OWNER_ID,
                SERVICE_ID,
                null,
                null
        )).isInstanceOf(ServiceNotFoundException.class);
        then(errorEventRepository).should().findErrorGroups(SERVICE_ID, null, null);
        then(errorEventRepository).should().countByLevel(SERVICE_ID, null, null);
    }

    @Test
    void listErrorsReturnsNotFoundForForeignOwnerAndDoesNotReadErrors() {
        given(serviceRepository.findByIdAndOwnerId(SERVICE_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> monitoredServiceService.listErrors(OTHER_OWNER_ID, SERVICE_ID))
                .isInstanceOf(ServiceNotFoundException.class);

        then(serviceRepository).should().findByIdAndOwnerId(SERVICE_ID, OTHER_OWNER_ID);
        then(errorEventRepository).shouldHaveNoInteractions();
    }

    private static MonitoredService service(String name) {
        return new MonitoredService(
                SERVICE_ID,
                OWNER_ID,
                PROJECT_ID,
                name,
                "api-key-hash",
                CREATED_AT
        );
    }

    private static ErrorEvent errorEvent() {
        return new ErrorEvent(
                UUID.randomUUID(),
                SERVICE_ID,
                ErrorLevel.ERROR,
                "Failure",
                "stack",
                CREATED_AT
        );
    }
}
