package com.developerecosystem.devpulse.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonitoringSummaryServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Mock
    private MonitoredServiceRepository serviceRepository;

    @Mock
    private ErrorEventRepository errorEventRepository;

    @InjectMocks
    private MonitoringSummaryService monitoringSummaryService;

    @Test
    void returnsServiceAndErrorCountsForProject() {
        MonitoredService first = service("First");
        MonitoredService second = service("Second");
        given(serviceRepository.findAllByProjectId(PROJECT_ID)).willReturn(List.of(first, second));
        given(errorEventRepository.countByServiceIdIn(List.of(first.id(), second.id()))).willReturn(5L);

        MonitoringSummaryApi.MonitoringSummary summary = monitoringSummaryService.getSummary(PROJECT_ID);

        assertThat(summary.projectId()).isEqualTo(PROJECT_ID);
        assertThat(summary.serviceCount()).isEqualTo(2);
        assertThat(summary.errorCount()).isEqualTo(5);
    }

    @Test
    void returnsOwnerScopedCountsForProject() {
        MonitoredService first = service("First");
        given(serviceRepository.findAllByOwnerIdAndProjectId(OWNER_ID, PROJECT_ID))
                .willReturn(List.of(first));
        given(errorEventRepository.countByServiceIdIn(List.of(first.id()))).willReturn(2L);

        MonitoringSummaryApi.MonitoringSummary summary =
                monitoringSummaryService.getSummary(OWNER_ID, PROJECT_ID);

        assertThat(summary.projectId()).isEqualTo(PROJECT_ID);
        assertThat(summary.serviceCount()).isEqualTo(1);
        assertThat(summary.errorCount()).isEqualTo(2);
    }

    @Test
    void returnsZeroErrorsWhenProjectHasNoServices() {
        given(serviceRepository.findAllByProjectId(PROJECT_ID)).willReturn(List.of());

        MonitoringSummaryApi.MonitoringSummary summary = monitoringSummaryService.getSummary(PROJECT_ID);

        assertThat(summary.serviceCount()).isZero();
        assertThat(summary.errorCount()).isZero();
        then(errorEventRepository).shouldHaveNoInteractions();
    }

    private static MonitoredService service(String name) {
        return new MonitoredService(
                UUID.randomUUID(),
                OWNER_ID,
                PROJECT_ID,
                name,
                UUID.randomUUID().toString(),
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
