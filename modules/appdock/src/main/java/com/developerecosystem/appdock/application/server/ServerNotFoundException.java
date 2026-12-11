package com.developerecosystem.appdock.application.server;

import java.util.UUID;

public class ServerNotFoundException extends RuntimeException {

    public ServerNotFoundException(UUID serverId) {
        super("Server with id '%s' was not found".formatted(serverId));
    }
}
