package com.developerecosystem.safebox.application.release;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReleaseServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID DEPLOYMENT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID SERVER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Instant COMPLETED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private ReleaseRepository releaseRepository;

    @InjectMocks
    private ReleaseService releaseService;

    @Test
    void registersReleaseFromDeploymentEvent() {
        DeploymentCompletedEvent event = event();
        given(releaseRepository.existsByDeploymentId(DEPLOYMENT_ID)).willReturn(false);
        given(releaseRepository.save(any(Release.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Optional<Release> release = releaseService.registerFromDeployment(event);

        assertThat(release).isPresent();
        assertThat(release.orElseThrow().id()).isNotNull();
        assertThat(release.orElseThrow().ownerId()).isEqualTo(OWNER_ID);
        assertThat(release.orElseThrow().projectId()).isEqualTo(PROJECT_ID);
        assertThat(release.orElseThrow().deploymentId()).isEqualTo(DEPLOYMENT_ID);
        assertThat(release.orElseThrow().version()).isEqualTo("1.4.0");
        assertThat(release.orElseThrow().backupId()).isNull();
        assertThat(release.orElseThrow().releasedAt()).isEqualTo(COMPLETED_AT);
    }

    @Test
    void ignoresRepeatedDeploymentEventByIdempotencyKey() {
        given(releaseRepository.existsByDeploymentId(DEPLOYMENT_ID)).willReturn(true);

        Optional<Release> release = releaseService.registerFromDeployment(event());

        assertThat(release).isEmpty();
        then(releaseRepository).should().existsByDeploymentId(DEPLOYMENT_ID);
        then(releaseRepository).should(never()).save(any());
    }

    @Test
    void repeatedDeploymentEventCreatesOnlyOneRelease() {
        given(releaseRepository.existsByDeploymentId(DEPLOYMENT_ID)).willReturn(false, true);
        given(releaseRepository.save(any(Release.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        assertThat(releaseService.registerFromDeployment(event())).isPresent();
        assertThat(releaseService.registerFromDeployment(event())).isEmpty();

        then(releaseRepository).should(times(2)).existsByDeploymentId(DEPLOYMENT_ID);
        then(releaseRepository).should(times(1)).save(any(Release.class));
    }

    @Test
    void listReturnsOnlyCurrentOwnerReleases() {
        List<Release> releases = List.of(release("1.0.0"), release("1.1.0"));
        given(releaseRepository.findAllByOwnerId(OWNER_ID)).willReturn(releases);

        assertThat(releaseService.list(OWNER_ID, null)).containsExactlyElementsOf(releases);
    }

    @Test
    void listFiltersByProjectForCurrentOwner() {
        List<Release> releases = List.of(release("1.0.0"));
        given(releaseRepository.findAllByOwnerIdAndProjectId(OWNER_ID, PROJECT_ID))
                .willReturn(releases);

        assertThat(releaseService.list(OWNER_ID, PROJECT_ID)).containsExactlyElementsOf(releases);
    }

    private static DeploymentCompletedEvent event() {
        return new DeploymentCompletedEvent(
                DEPLOYMENT_ID,
                PROJECT_ID,
                SERVER_ID,
                OWNER_ID,
                "1.4.0",
                COMPLETED_AT
        );
    }

    private static Release release(String version) {
        return new Release(
                UUID.randomUUID(),
                OWNER_ID,
                PROJECT_ID,
                UUID.randomUUID(),
                version,
                null,
                COMPLETED_AT
        );
    }
}
