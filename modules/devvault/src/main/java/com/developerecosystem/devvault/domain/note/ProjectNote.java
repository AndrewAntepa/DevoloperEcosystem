package com.developerecosystem.devvault.domain.note;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProjectNote(
        UUID id,
        UUID ownerId,
        UUID projectId,
        NoteType type,
        String title,
        String content,
        Instant createdAt,
        Instant updatedAt
) {

    public ProjectNote {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(content, "content must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        title = title.trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (title.length() > 255) {
            throw new IllegalArgumentException("title must not exceed 255 characters");
        }
        content = content.trim();
        if (content.isEmpty()) {
            throw new IllegalArgumentException("content must not be blank");
        }
    }

    public static ProjectNote create(
            UUID ownerId,
            UUID projectId,
            NoteType type,
            String title,
            String content
    ) {
        Instant now = Instant.now();
        return new ProjectNote(
                UUID.randomUUID(),
                ownerId,
                projectId,
                type,
                title,
                content,
                now,
                now
        );
    }

    public ProjectNote update(NoteType type, String title, String content, Instant updatedAt) {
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
