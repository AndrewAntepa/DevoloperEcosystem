package com.developerecosystem.appdock.application.server;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.domain.server.Environment;
import com.developerecosystem.appdock.domain.server.Server;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ServerService {

    private final ServerRepository serverRepository;

    public ServerService(ServerRepository serverRepository) {
        this.serverRepository = serverRepository;
    }

    public Server create(UUID ownerId, String name, String host, Environment environment) {
        return serverRepository.save(Server.create(ownerId, name, host, environment));
    }

    @Transactional(readOnly = true)
    public List<Server> list(UUID ownerId) {
        return serverRepository.findAllByOwnerId(ownerId);
    }
}
