package com.developerecosystem.safebox.infrastructure.persistence;

import com.developerecosystem.safebox.domain.backup.Backup;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "backups", schema = "safebox")
public class BackupJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(nullable = false, length = 255)
    private String label;

    @Column(name = "storage_path", nullable = false, length = 1024)
    private String storagePath;

    @Column(name = "checksum_sha256", nullable = false, length = 64)
    private String checksumSha256;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BackupJpaEntity() {
    }

    private BackupJpaEntity(
            UUID id,
            UUID ownerId,
            UUID projectId,
            String label,
            String storagePath,
            String checksumSha256,
            Instant createdAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.projectId = projectId;
        this.label = label;
        this.storagePath = storagePath;
        this.checksumSha256 = checksumSha256;
        this.createdAt = createdAt;
    }

    static BackupJpaEntity fromDomain(Backup backup) {
        return new BackupJpaEntity(
                backup.id(),
                backup.ownerId(),
                backup.projectId(),
                backup.label(),
                backup.storagePath(),
                backup.checksumSha256(),
                backup.createdAt()
        );
    }

    Backup toDomain() {
        return new Backup(
                id,
                ownerId,
                projectId,
                label,
                storagePath,
                checksumSha256,
                createdAt
        );
    }
}
