package com.developerecosystem.devvault.infrastructure.persistence;

import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "project_notes", schema = "devvault")
public class ProjectNoteJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "project_id", nullable = false)
    private UUID projectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private NoteType type;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProjectNoteJpaEntity() {
    }

    private ProjectNoteJpaEntity(
            UUID id,
            UUID ownerId,
            UUID projectId,
            NoteType type,
            String title,
            String content,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.projectId = projectId;
        this.type = type;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    static ProjectNoteJpaEntity fromDomain(ProjectNote note) {
        return new ProjectNoteJpaEntity(
                note.id(),
                note.ownerId(),
                note.projectId(),
                note.type(),
                note.title(),
                note.content(),
                note.createdAt(),
                note.updatedAt()
        );
    }

    ProjectNote toDomain() {
        return new ProjectNote(
                id,
                ownerId,
                projectId,
                type,
                title,
                content,
                createdAt,
                updatedAt
        );
    }
}
