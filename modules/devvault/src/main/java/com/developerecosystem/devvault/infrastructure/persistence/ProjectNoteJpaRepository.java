package com.developerecosystem.devvault.infrastructure.persistence;

import com.developerecosystem.devvault.domain.note.NoteType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectNoteJpaRepository extends JpaRepository<ProjectNoteJpaEntity, UUID> {

    Optional<ProjectNoteJpaEntity> findByIdAndOwnerIdAndProjectId(
            UUID id,
            UUID ownerId,
            UUID projectId
    );

    List<ProjectNoteJpaEntity> findAllByOwnerIdAndProjectIdOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<ProjectNoteJpaEntity> findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId,
            NoteType type
    );
}
