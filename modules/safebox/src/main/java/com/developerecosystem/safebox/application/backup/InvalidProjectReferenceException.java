package com.developerecosystem.safebox.application.backup;

import java.util.UUID;

public class InvalidProjectReferenceException extends RuntimeException {

    public InvalidProjectReferenceException(UUID projectId) {
        super("Project not found: " + projectId);
    }
}
