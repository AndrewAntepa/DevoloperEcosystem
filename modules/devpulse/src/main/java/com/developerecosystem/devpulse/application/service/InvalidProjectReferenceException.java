package com.developerecosystem.devpulse.application.service;

import java.util.UUID;

public class InvalidProjectReferenceException extends RuntimeException {

    public InvalidProjectReferenceException(UUID projectId) {
        super("Project not found: " + projectId);
    }
}
