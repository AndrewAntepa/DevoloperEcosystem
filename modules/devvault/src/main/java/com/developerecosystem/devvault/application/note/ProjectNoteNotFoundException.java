package com.developerecosystem.devvault.application.note;

import java.util.UUID;

public class ProjectNoteNotFoundException extends RuntimeException {

    public ProjectNoteNotFoundException(UUID noteId) {
        super("Note with id '%s' was not found".formatted(noteId));
    }
}
