package com.developerecosystem.devvault.application.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.developerecosystem.devvault.application.project.ProjectNotFoundException;
import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import com.developerecosystem.devvault.domain.note.ProjectNoteRepository;
import com.developerecosystem.devvault.domain.project.Project;
import com.developerecosystem.devvault.domain.project.ProjectRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectNoteServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID OTHER_PROJECT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID NOTE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectNoteRepository noteRepository;

    private ProjectNoteService noteService;

    @BeforeEach
    void setUp() {
        noteService = new ProjectNoteService(projectRepository, noteRepository);
    }

    @Test
    void createValidatesProjectOwnershipAndNormalizesFields() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        given(noteRepository.save(any(ProjectNote.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        ProjectNote note = noteService.create(
                OWNER_ID,
                PROJECT_ID,
                NoteType.ADR,
                "  Use modular monolith  ",
                "  Decision content  "
        );

        assertThat(note.id()).isNotNull();
        assertThat(note.ownerId()).isEqualTo(OWNER_ID);
        assertThat(note.projectId()).isEqualTo(PROJECT_ID);
        assertThat(note.type()).isEqualTo(NoteType.ADR);
        assertThat(note.title()).isEqualTo("Use modular monolith");
        assertThat(note.content()).isEqualTo("Decision content");
    }

    @Test
    void createRejectsForeignProject() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.create(
                OTHER_OWNER_ID,
                PROJECT_ID,
                NoteType.NOTE,
                "Title",
                "Content"
        )).isInstanceOf(ProjectNotFoundException.class);

        then(noteRepository).should(never()).save(any());
    }

    @Test
    void listFiltersByTypeOnlyForOwnedProject() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        List<ProjectNote> notes = List.of(note(NoteType.DOC));
        given(noteRepository.findAllByOwnerIdAndProjectIdAndTypeOrderByUpdatedAtDesc(
                OWNER_ID,
                PROJECT_ID,
                NoteType.DOC
        )).willReturn(notes);

        assertThat(noteService.list(OWNER_ID, PROJECT_ID, NoteType.DOC))
                .containsExactlyElementsOf(notes);
    }

    @Test
    void listRejectsForeignProject() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.list(OTHER_OWNER_ID, PROJECT_ID, null))
                .isInstanceOf(ProjectNotFoundException.class);

        then(noteRepository).shouldHaveNoInteractions();
    }

    @Test
    void updateRejectsNoteOwnedByAnotherUser() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.update(
                OTHER_OWNER_ID,
                PROJECT_ID,
                NOTE_ID,
                NoteType.NOTE,
                "Updated",
                "Updated content"
        )).isInstanceOf(ProjectNotFoundException.class);

        then(noteRepository).shouldHaveNoInteractions();
    }

    @Test
    void updateRejectsNoteBelongingToAnotherProject() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        given(noteRepository.findByIdAndOwnerIdAndProjectId(
                NOTE_ID,
                OWNER_ID,
                PROJECT_ID
        )).willReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.update(
                OWNER_ID,
                PROJECT_ID,
                NOTE_ID,
                NoteType.NOTE,
                "Updated",
                "Updated content"
        )).isInstanceOf(ProjectNoteNotFoundException.class);

        then(noteRepository).should(never()).save(any());
    }

    @Test
    void updateModifiesOwnedNote() {
        ProjectNote existing = note(NoteType.NOTE);
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        given(noteRepository.findByIdAndOwnerIdAndProjectId(NOTE_ID, OWNER_ID, PROJECT_ID))
                .willReturn(Optional.of(existing));
        given(noteRepository.save(any(ProjectNote.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        ProjectNote updated = noteService.update(
                OWNER_ID,
                PROJECT_ID,
                NOTE_ID,
                NoteType.DOC,
                "Updated title",
                "Updated content"
        );

        assertThat(updated.type()).isEqualTo(NoteType.DOC);
        assertThat(updated.title()).isEqualTo("Updated title");
        assertThat(updated.content()).isEqualTo("Updated content");
        assertThat(updated.createdAt()).isEqualTo(CREATED_AT);
        assertThat(updated.updatedAt()).isAfterOrEqualTo(CREATED_AT);
    }

    @Test
    void deleteRejectsForeignOwnerAndProject() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        given(noteRepository.findByIdAndOwnerIdAndProjectId(NOTE_ID, OWNER_ID, PROJECT_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> noteService.delete(OWNER_ID, PROJECT_ID, NOTE_ID))
                .isInstanceOf(ProjectNoteNotFoundException.class);

        then(noteRepository).should(never()).delete(any());
    }

    @Test
    void deleteRemovesOwnedNote() {
        ProjectNote existing = note(NoteType.NOTE);
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project()));
        given(noteRepository.findByIdAndOwnerIdAndProjectId(NOTE_ID, OWNER_ID, PROJECT_ID))
                .willReturn(Optional.of(existing));

        noteService.delete(OWNER_ID, PROJECT_ID, NOTE_ID);

        then(noteRepository).should().delete(existing);
    }

    private static Project project() {
        return new Project(
                PROJECT_ID,
                OWNER_ID,
                "Project",
                null,
                null,
                CREATED_AT,
                CREATED_AT
        );
    }

    private static ProjectNote note(NoteType type) {
        return new ProjectNote(
                NOTE_ID,
                OWNER_ID,
                PROJECT_ID,
                type,
                "Title",
                "Content",
                CREATED_AT,
                CREATED_AT
        );
    }
}
