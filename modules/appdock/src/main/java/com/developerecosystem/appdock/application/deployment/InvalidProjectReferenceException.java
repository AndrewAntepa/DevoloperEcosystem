package com.developerecosystem.appdock.application.deployment;

import java.util.UUID;

public class InvalidProjectReferenceException extends RuntimeException {

    public InvalidProjectReferenceException(UUID projectId) {
        super("Project not found: " + projectId);
    }
}
