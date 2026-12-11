package com.developerecosystem.appdock.domain.server;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServerRepository {

    Server save(Server server);

    Optional<Server> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Server> findAllByOwnerId(UUID ownerId);
}
