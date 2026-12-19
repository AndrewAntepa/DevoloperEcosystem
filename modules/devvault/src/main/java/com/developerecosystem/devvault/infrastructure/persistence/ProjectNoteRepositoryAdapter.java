package com.developerecosystem.devvault.infrastructure.persistence;

import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import com.developerecosystem.devvault.domain.note.ProjectNoteRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectNoteRepositoryAdapter implements ProjectNoteRepository {

    private final ProjectNoteJpaRepository noteJpaRepository;

    public ProjectNoteRepositoryAdapter(ProjectNoteJpaRepository noteJpaRepository) {
        this.noteJpaRepository = noteJpaRepository;
    }

    @Override
    public ProjectNote save(ProjectNote note) {
        return noteJpaRepository.save(ProjectNoteJpaEntity.fromDomain(note)).toDomain();
    }

    @Override
    public Optional<ProjectNote> findByIdAndOwnerIdAndProjectId(
            UUID id,
            UUID ownerId,
            UUID projectId
    ) {
        return noteJpaRepository.findByIdAndOwnerIdAndProjectId(id, ownerId, projectId)
                .map(ProjectNoteJpaEntity::toDomain);
    }

    @Override
    public List<ProjectNote> findAllByOwnerIdAndProjectIdOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId
    ) {
        return noteJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByUpdatedAtDesc(ownerId, projectId).stream()
                .map(ProjectNoteJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<ProjectNote> findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
            UUID ownerId,
            UUID projectId,
            NoteType type
    ) {
        return noteJpaRepository
                .findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
                        ownerId,
                        projectId,
                        type
                ).stream()
                .map(ProjectNoteJpaEntity::toDomain)
                .toList();
    }

    @Override
    public void delete(ProjectNote note) {
        noteJpaRepository.deleteById(note.id());
    }
}
