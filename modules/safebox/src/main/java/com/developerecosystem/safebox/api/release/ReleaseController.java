package com.developerecosystem.safebox.api.release;

import com.developerecosystem.safebox.application.release.ReleaseService;
import com.developerecosystem.safebox.domain.release.Release;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
@RequestMapping("/api/v1/safebox/releases")
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReleaseController {

    private final ReleaseService releaseService;

    public ReleaseController(ReleaseService releaseService) {
        this.releaseService = releaseService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReleaseResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateReleaseRequest request
    ) {
        Release release = releaseService.createRelease(
                currentUserId(authentication),
                request.projectId(),
                request.version(),
                request.backupId(),
                request.summary(),
                request.newFeatures(),
                request.bugFixes(),
                request.knownIssues()
        );
        return ReleaseResponse.from(release);
    }

    @PutMapping("/{releaseId}/patch-note")
    public ReleaseResponse updatePatchNote(
            Authentication authentication,
            @PathVariable UUID releaseId,
            @Valid @RequestBody UpdatePatchNoteRequest request
    ) {
        Release release = releaseService.updatePatchNote(
                currentUserId(authentication),
                releaseId,
                request.summary(),
                request.newFeatures(),
                request.bugFixes(),
                request.knownIssues()
        );
        return ReleaseResponse.from(release);
    }

    @GetMapping
    public List<ReleaseResponse> list(
            Authentication authentication,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return releaseService
                .list(currentUserId(authentication), projectId, page, size).stream()
                .map(ReleaseResponse::from)
                .toList();
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
