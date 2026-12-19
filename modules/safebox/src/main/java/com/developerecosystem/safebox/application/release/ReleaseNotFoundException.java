package com.developerecosystem.safebox.application.release;

import java.util.UUID;

public class ReleaseNotFoundException extends RuntimeException {

    public ReleaseNotFoundException(UUID releaseId) {
        super("Release with id '%s' was not found".formatted(releaseId));
    }
}
