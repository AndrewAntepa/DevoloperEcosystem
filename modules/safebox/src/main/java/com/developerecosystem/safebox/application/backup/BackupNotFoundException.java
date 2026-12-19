package com.developerecosystem.safebox.application.backup;

import java.util.UUID;

public class BackupNotFoundException extends RuntimeException {

    public BackupNotFoundException(UUID backupId) {
        super("Backup with id '%s' was not found".formatted(backupId));
    }
}
