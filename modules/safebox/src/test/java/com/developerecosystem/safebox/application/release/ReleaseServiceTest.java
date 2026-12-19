package com.developerecosystem.safebox.application.release;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.developerecosystem.safebox.application.backup.BackupNotFoundException;
import com.developerecosystem.safebox.application.backup.InvalidProjectReferenceException;
import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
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
class ReleaseServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID DEPLOYMENT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID SERVER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID RELEASE_ID = UUID.fromString("66666666-6666-6666-6666-666666666666");
    private static final UUID BACKUP_ID = UUID.fromString("77777777-7777-7777-7777-777777777777");
    private static final Instant COMPLETED_AT = Instant.parse("2026-01-01T00:00:00Z");
    private static final String CHECKSUM =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Mock
    private ReleaseRepository releaseRepository;

    @Mock
    private BackupRepository backupRepository;

    @Mock
    private ProjectAccessApi projectAccessApi;

    private ReleaseService releaseService;

    @BeforeEach
    void setUp() {
        releaseService = new ReleaseService(
                releaseRepository,
                backupRepository,
                Optional.of(projectAccessApi)
        );
    }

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
        assertThat(release.orElseThrow().summary()).isNull();
        assertThat(release.orElseThrow().updatedAt()).isEqualTo(COMPLETED_AT);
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
    void createReleaseStoresVersionBackupAndPatchNoteForOwner() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(backupRepository.findByIdAndOwnerId(BACKUP_ID, OWNER_ID))
                .willReturn(Optional.of(backup()));
        given(releaseRepository.save(any(Release.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Release release = releaseService.createRelease(
                OWNER_ID,
                PROJECT_ID,
                "  2.1.0  ",
                BACKUP_ID,
                "  Summary  ",
                "New features",
                "Bug fixes",
                "Known issues"
        );

        assertThat(release.id()).isNotNull();
        assertThat(release.ownerId()).isEqualTo(OWNER_ID);
        assertThat(release.projectId()).isEqualTo(PROJECT_ID);
        assertThat(release.deploymentId()).isNull();
        assertThat(release.version()).isEqualTo("2.1.0");
        assertThat(release.backupId()).isEqualTo(BACKUP_ID);
        assertThat(release.summary()).isEqualTo("Summary");
        assertThat(release.newFeatures()).isEqualTo("New features");
        assertThat(release.bugFixes()).isEqualTo("Bug fixes");
        assertThat(release.knownIssues()).isEqualTo("Known issues");
        assertThat(release.updatedAt()).isEqualTo(release.releasedAt());
    }

    @Test
    void createReleaseRejectsForeignProject() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(false);

        assertThatThrownBy(() -> releaseService.createRelease(
                OWNER_ID,
                PROJECT_ID,
                "2.1.0",
                null,
                "Summary",
                null,
                null,
                null
        )).isInstanceOf(InvalidProjectReferenceException.class);

        then(releaseRepository).should(never()).save(any());
    }

    @Test
    void createReleaseRejectsForeignBackup() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(backupRepository.findByIdAndOwnerId(BACKUP_ID, OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> releaseService.createRelease(
                OWNER_ID,
                PROJECT_ID,
                "2.1.0",
                BACKUP_ID,
                "Summary",
                null,
                null,
                null
        )).isInstanceOf(BackupNotFoundException.class);

        then(releaseRepository).should(never()).save(any());
    }

    @Test
    void updatePatchNoteForOwnedRelease() {
        Release existing = release("1.0.0");
        given(releaseRepository.findByIdAndOwnerId(RELEASE_ID, OWNER_ID))
                .willReturn(Optional.of(existing));
        given(releaseRepository.save(any(Release.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Release updated = releaseService.updatePatchNote(
                OWNER_ID,
                RELEASE_ID,
                "Patch summary",
                "Feature A",
                "Fix B",
                "Issue C"
        );

        assertThat(updated.id()).isEqualTo(RELEASE_ID);
        assertThat(updated.version()).isEqualTo("1.0.0");
        assertThat(updated.summary()).isEqualTo("Patch summary");
        assertThat(updated.newFeatures()).isEqualTo("Feature A");
        assertThat(updated.bugFixes()).isEqualTo("Fix B");
        assertThat(updated.knownIssues()).isEqualTo("Issue C");
        assertThat(updated.releasedAt()).isEqualTo(COMPLETED_AT);
        assertThat(updated.updatedAt()).isAfterOrEqualTo(COMPLETED_AT);
    }

    @Test
    void updatePatchNoteRejectsReleaseOwnedByAnotherUser() {
        given(releaseRepository.findByIdAndOwnerId(RELEASE_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> releaseService.updatePatchNote(
                OTHER_OWNER_ID,
                RELEASE_ID,
                "Hacked",
                null,
                null,
                null
        )).isInstanceOf(ReleaseNotFoundException.class);

        then(releaseRepository).should(never()).save(any());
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

    private static Backup backup() {
        return new Backup(
                BACKUP_ID,
                OWNER_ID,
                PROJECT_ID,
                "Backup",
                "/backups/a.tar.gz",
                CHECKSUM,
                COMPLETED_AT
        );
    }

    private static Release release(String version) {
        return new Release(
                RELEASE_ID,
                OWNER_ID,
                PROJECT_ID,
                UUID.randomUUID(),
                version,
                null,
                null,
                null,
                null,
                null,
                COMPLETED_AT,
                COMPLETED_AT
        );
    }
}
