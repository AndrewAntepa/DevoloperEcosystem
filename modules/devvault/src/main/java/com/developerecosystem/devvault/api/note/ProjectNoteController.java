package com.developerecosystem.devvault.api.note;

import com.developerecosystem.devvault.application.note.ProjectNoteService;
import com.developerecosystem.devvault.domain.note.NoteType;
import com.developerecosystem.devvault.domain.note.ProjectNote;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/devvault/projects/{projectId}/notes")
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectNoteController {

    private final ProjectNoteService projectNoteService;

    public ProjectNoteController(ProjectNoteService projectNoteService) {
        this.projectNoteService = projectNoteService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectNoteResponse create(
            Authentication authentication,
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateProjectNoteRequest request
    ) {
        ProjectNote note = projectNoteService.create(
                currentUserId(authentication),
                projectId,
                request.type(),
                request.title(),
                request.content()
        );
        return ProjectNoteResponse.from(note);
    }

    @GetMapping
    public List<ProjectNoteResponse> list(
            Authentication authentication,
            @PathVariable UUID projectId,
            @RequestParam(required = false) NoteType type
    ) {
        return projectNoteService.list(currentUserId(authentication), projectId, type).stream()
                .map(ProjectNoteResponse::from)
                .toList();
    }

    @PutMapping("/{noteId}")
    public ProjectNoteResponse update(
            Authentication authentication,
            @PathVariable UUID projectId,
            @PathVariable UUID noteId,
            @Valid @RequestBody UpdateProjectNoteRequest request
    ) {
        ProjectNote note = projectNoteService.update(
                currentUserId(authentication),
                projectId,
                noteId,
                request.type(),
                request.title(),
                request.content()
        );
        return ProjectNoteResponse.from(note);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            Authentication authentication,
            @PathVariable UUID projectId,
            @PathVariable UUID noteId
    ) {
        projectNoteService.delete(currentUserId(authentication), projectId, noteId);
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
