package com.developerecosystem.safebox.api.release;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.application.release.ReleaseService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/safebox/releases")
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReleaseController {

    private final ReleaseService releaseService;

    public ReleaseController(ReleaseService releaseService) {
        this.releaseService = releaseService;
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
