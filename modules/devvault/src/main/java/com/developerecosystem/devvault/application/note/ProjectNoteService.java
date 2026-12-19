package com.developerecosystem.devvault.application.note;

import com.developerecosystem.devvault.application.project.ProjectNotFoundException;
import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import com.developerecosystem.devvault.domain.note.ProjectNoteRepository;
import com.developerecosystem.devvault.domain.project.ProjectRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectNoteService {

    private final ProjectRepository projectRepository;
    private final ProjectNoteRepository noteRepository;

    public ProjectNoteService(
            ProjectRepository projectRepository,
            ProjectNoteRepository noteRepository
    ) {
        this.projectRepository = projectRepository;
        this.noteRepository = noteRepository;
    }

    public ProjectNote create(
            UUID ownerId,
            UUID projectId,
            NoteType type,
            String title,
            String content
    ) {
        requireOwnedProject(ownerId, projectId);
        return noteRepository.save(ProjectNote.create(ownerId, projectId, type, title, content));
    }

    @Transactional(readOnly = true)
    public List<ProjectNote> list(UUID ownerId, UUID projectId, NoteType type) {
        requireOwnedProject(ownerId, projectId);
        if (type == null) {
            return noteRepository.findAllByOwnerIdAndProjectIdOrderByUpdatedAtDesc(
                    ownerId,
                    projectId
            );
        }
        return noteRepository.findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
                ownerId,
                projectId,
                type
        );
    }

    public ProjectNote update(
            UUID ownerId,
            UUID projectId,
            UUID noteId,
            NoteType type,
            String title,
            String content
    ) {
        requireOwnedProject(ownerId, projectId);
        ProjectNote note = findOwnedNote(ownerId, projectId, noteId);
        ProjectNote updated = note.update(type, title, content, Instant.now());
        return noteRepository.save(updated);
    }

    public void delete(UUID ownerId, UUID projectId, UUID noteId) {
        requireOwnedProject(ownerId, projectId);
        ProjectNote note = findOwnedNote(ownerId, projectId, noteId);
        noteRepository.delete(note);
    }

    private ProjectNote findOwnedNote(UUID ownerId, UUID projectId, UUID noteId) {
        return noteRepository.findByIdAndOwnerIdAndProjectId(noteId, ownerId, projectId)
                .orElseThrow(() -> new ProjectNoteNotFoundException(noteId));
    }

    private void requireOwnedProject(UUID ownerId, UUID projectId) {
        projectRepository.findByIdAndOwnerId(projectId, ownerId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }
}
