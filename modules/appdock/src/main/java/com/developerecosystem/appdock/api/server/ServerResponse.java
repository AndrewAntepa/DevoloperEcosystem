package com.developerecosystem.appdock.api.server;

import com.developerecosystem.appdock.domain.server.Environment;
import com.developerecosystem.appdock.domain.server.Server;
import java.time.Instant;
import java.util.UUID;

public record ServerResponse(
        UUID id,
        UUID ownerId,
        String name,
        String host,
        Environment environment,
        Instant createdAt
) {

    public static ServerResponse from(Server server) {
        return new ServerResponse(
                server.id(),
                server.ownerId(),
                server.name(),
                server.host(),
                server.environment(),
                server.createdAt()
        );
    }
}
