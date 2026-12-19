package com.developerecosystem.devvault.api.note;

import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import java.time.Instant;
import java.util.UUID;

public record ProjectNoteResponse(
        UUID id,
        UUID ownerId,
        UUID projectId,
        NoteType type,
        String title,
        String content,
        Instant createdAt,
        Instant updatedAt
) {

    public static ProjectNoteResponse from(ProjectNote note) {
        return new ProjectNoteResponse(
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
}
