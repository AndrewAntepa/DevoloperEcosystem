package com.developerecosystem.devvault.api.note;

import com.developerecosystem.devvault.domain.note.NoteType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateProjectNoteRequest(
        @NotNull(message = "type must not be null")
        NoteType type,

        @NotBlank(message = "title must not be blank")
        @Size(max = 255, message = "title must not exceed 255 characters")
        String title,

        @NotBlank(message = "content must not be blank")
        String content
) {
}
