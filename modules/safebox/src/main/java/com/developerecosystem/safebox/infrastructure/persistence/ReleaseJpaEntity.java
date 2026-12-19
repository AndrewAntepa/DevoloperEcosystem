package com.developerecosystem.safebox.infrastructure.persistence;

import com.developerecosystem.safebox.domain.release.Release;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "releases", schema = "safebox")
public class ReleaseJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "deployment_id", unique = true)
    private UUID deploymentId;

    @Column(nullable = false, length = 100)
    private String version;

    @Column(name = "backup_id")
    private UUID backupId;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(name = "new_features", columnDefinition = "TEXT")
    private String newFeatures;

    @Column(name = "bug_fixes", columnDefinition = "TEXT")
    private String bugFixes;

    @Column(name = "known_issues", columnDefinition = "TEXT")
    private String knownIssues;

    @Column(name = "released_at", nullable = false)
    private Instant releasedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReleaseJpaEntity() {
    }

    private ReleaseJpaEntity(
            UUID id,
            UUID ownerId,
            UUID projectId,
            UUID deploymentId,
            String version,
            UUID backupId,
            String summary,
            String newFeatures,
            String bugFixes,
            String knownIssues,
            Instant releasedAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.projectId = projectId;
        this.deploymentId = deploymentId;
        this.version = version;
        this.backupId = backupId;
        this.summary = summary;
        this.newFeatures = newFeatures;
        this.bugFixes = bugFixes;
        this.knownIssues = knownIssues;
        this.releasedAt = releasedAt;
        this.updatedAt = updatedAt;
    }

    static ReleaseJpaEntity fromDomain(Release release) {
        return new ReleaseJpaEntity(
                release.id(),
                release.ownerId(),
                release.projectId(),
                release.deploymentId(),
                release.version(),
                release.backupId(),
                release.summary(),
                release.newFeatures(),
                release.bugFixes(),
                release.knownIssues(),
                release.releasedAt(),
                release.updatedAt()
        );
    }

    Release toDomain() {
        return new Release(
                id,
                ownerId,
                projectId,
                deploymentId,
                version,
                backupId,
                summary,
                newFeatures,
                bugFixes,
                knownIssues,
                releasedAt,
                updatedAt
        );
    }
}
