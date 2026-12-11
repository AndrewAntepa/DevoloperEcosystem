package com.developerecosystem.devvault.infrastructure.persistence;

import com.developerecosystem.devvault.domain.project.Project;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "projects", schema = "devvault")
public class ProjectJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 4000)
    private String description;

    @Column(name = "repo_url", length = 2048)
    private String repoUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProjectJpaEntity() {
    }

    private ProjectJpaEntity(
            UUID id,
            UUID ownerId,
            String name,
            String description,
            String repoUrl,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.description = description;
        this.repoUrl = repoUrl;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    static ProjectJpaEntity fromDomain(Project project) {
        return new ProjectJpaEntity(
                project.id(),
                project.ownerId(),
                project.name(),
                project.description(),
                project.repoUrl(),
                project.createdAt(),
                project.updatedAt()
        );
    }

    Project toDomain() {
        return new Project(
                id,
                ownerId,
                name,
                description,
                repoUrl,
                createdAt,
                updatedAt
        );
    }
}
