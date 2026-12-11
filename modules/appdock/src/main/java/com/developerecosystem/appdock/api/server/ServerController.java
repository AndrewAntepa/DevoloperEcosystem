package com.developerecosystem.appdock.api.server;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.server.ServerService;
import com.developerecosystem.appdock.domain.server.Server;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/appdock/servers")
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ServerController {

    private final ServerService serverService;

    public ServerController(ServerService serverService) {
        this.serverService = serverService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServerResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateServerRequest request
    ) {
        Server server = serverService.create(
                currentUserId(authentication),
                request.name(),
                request.host(),
                request.environment()
        );
        return ServerResponse.from(server);
    }

    @GetMapping
    public List<ServerResponse> list(Authentication authentication) {
        return serverService.list(currentUserId(authentication)).stream()
                .map(ServerResponse::from)
                .toList();
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
