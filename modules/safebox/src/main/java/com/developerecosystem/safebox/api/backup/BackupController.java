package com.developerecosystem.safebox.api.backup;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.application.backup.BackupService;
import com.developerecosystem.safebox.domain.backup.Backup;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/safebox/backups")
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BackupController {

    private final BackupService backupService;

    public BackupController(BackupService backupService) {
        this.backupService = backupService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BackupResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateBackupRequest request
    ) {
        Backup backup = backupService.create(
                currentUserId(authentication),
                request.projectId(),
                request.label(),
                request.storagePath(),
                request.checksumSha256()
        );
        return BackupResponse.from(backup);
    }

    @GetMapping
    public List<BackupResponse> list(
            Authentication authentication,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return backupService
                .list(currentUserId(authentication), projectId, page, size).stream()
                .map(BackupResponse::from)
                .toList();
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
