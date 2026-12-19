package com.developerecosystem.appdock.api.deployment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.deployment.DeploymentService;
import com.developerecosystem.appdock.domain.deployment.Deployment;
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
@RequestMapping("/api/v1/appdock/deployments")
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeploymentController {

    private final DeploymentService deploymentService;

    public DeploymentController(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeploymentResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateDeploymentRequest request
    ) {
        Deployment deployment = deploymentService.create(
                currentUserId(authentication),
                request.serverId(),
                request.projectId(),
                request.version(),
                request.status(),
                request.logOutput(),
                request.previousDeploymentId()
        );
        return DeploymentResponse.from(deployment);
    }

    @GetMapping
    public List<DeploymentResponse> list(
            Authentication authentication,
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) UUID serverId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return deploymentService
                .list(currentUserId(authentication), projectId, serverId, page, size).stream()
                .map(DeploymentResponse::from)
                .toList();
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
