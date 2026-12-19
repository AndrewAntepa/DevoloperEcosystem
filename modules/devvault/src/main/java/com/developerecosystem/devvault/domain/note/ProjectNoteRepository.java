package com.developerecosystem.devvault.domain.note;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectNoteRepository {

    ProjectNote save(ProjectNote note);

    Optional<ProjectNote> findByIdAndOwnerIdAndProjectId(
            UUID id,
            UUID ownerId,
            UUID projectId
    );

    List<ProjectNote> findAllByOwnerIdAndProjectIdOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<ProjectNote> findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId,
            NoteType type
    );

    void delete(ProjectNote note);
}
