package com.developerecosystem.appdock.application.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.developerecosystem.appdock.domain.server.Environment;
import com.developerecosystem.appdock.domain.server.Server;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ServerServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Mock
    private ServerRepository serverRepository;

    @InjectMocks
    private ServerService serverService;

    @Test
    void createAssignsOwnerAndNormalizesFields() {
        given(serverRepository.save(any(Server.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Server server = serverService.create(
                OWNER_ID,
                "  Production API  ",
                "  api.example.com  ",
                Environment.PROD
        );

        assertThat(server.id()).isNotNull();
        assertThat(server.ownerId()).isEqualTo(OWNER_ID);
        assertThat(server.name()).isEqualTo("Production API");
        assertThat(server.host()).isEqualTo("api.example.com");
        assertThat(server.environment()).isEqualTo(Environment.PROD);
        assertThat(server.createdAt()).isNotNull();
    }

    @Test
    void listReturnsOnlyCurrentOwnerServers() {
        List<Server> servers = List.of(server("First"), server("Second"));
        given(serverRepository.findAllByOwnerId(OWNER_ID)).willReturn(servers);

        assertThat(serverService.list(OWNER_ID)).containsExactlyElementsOf(servers);
    }

    private static Server server(String name) {
        return new Server(
                UUID.randomUUID(),
                OWNER_ID,
                name,
                "host.example.com",
                Environment.DEV,
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
