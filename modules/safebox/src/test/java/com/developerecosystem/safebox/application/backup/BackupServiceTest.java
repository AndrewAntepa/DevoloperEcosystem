package com.developerecosystem.safebox.application.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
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
class BackupServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final String CHECKSUM = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Mock
    private BackupRepository backupRepository;

    @Mock
    private ProjectAccessApi projectAccessApi;

    private BackupService backupService;

    @BeforeEach
    void setUp() {
        backupService = new BackupService(backupRepository, Optional.of(projectAccessApi));
    }

    @Test
    void createAssignsOwnerAndNormalizesFields() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(backupRepository.save(any(Backup.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Backup backup = backupService.create(
                OWNER_ID,
                PROJECT_ID,
                "  Nightly backup  ",
                "  /backups/nightly.tar.gz  ",
                CHECKSUM.toUpperCase()
        );

        assertThat(backup.id()).isNotNull();
        assertThat(backup.ownerId()).isEqualTo(OWNER_ID);
        assertThat(backup.projectId()).isEqualTo(PROJECT_ID);
        assertThat(backup.label()).isEqualTo("Nightly backup");
        assertThat(backup.storagePath()).isEqualTo("/backups/nightly.tar.gz");
        assertThat(backup.checksumSha256()).isEqualTo(CHECKSUM);
        assertThat(backup.createdAt()).isNotNull();
    }

    @Test
    void createRejectsProjectOwnedByAnotherUser() {
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(false);

        assertThatThrownBy(() -> backupService.create(
                OWNER_ID,
                PROJECT_ID,
                "Nightly backup",
                "/backups/nightly.tar.gz",
                CHECKSUM
        )).isInstanceOf(InvalidProjectReferenceException.class);

        then(backupRepository).should(never()).save(any());
    }

    @Test
    void listReturnsOnlyCurrentOwnerBackups() {
        List<Backup> backups = List.of(backup("First"), backup("Second"));
        given(backupRepository.findAllByOwnerId(OWNER_ID)).willReturn(backups);

        assertThat(backupService.list(OWNER_ID, null)).containsExactlyElementsOf(backups);
    }

    @Test
    void listFiltersByProjectForCurrentOwner() {
        List<Backup> backups = List.of(backup("First"));
        given(backupRepository.findAllByOwnerIdAndProjectId(OWNER_ID, PROJECT_ID))
                .willReturn(backups);

        assertThat(backupService.list(OWNER_ID, PROJECT_ID)).containsExactlyElementsOf(backups);
    }

    private static Backup backup(String label) {
        return new Backup(
                UUID.randomUUID(),
                OWNER_ID,
                PROJECT_ID,
                label,
                "/backups/file.tar.gz",
                CHECKSUM,
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
