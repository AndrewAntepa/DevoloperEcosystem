package com.developerecosystem.safebox.infrastructure.event;

import static org.mockito.BDDMockito.then;

import com.developerecosystem.safebox.application.release.ReleaseService;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeploymentCompletedEventListenerTest {

    @Mock
    private ReleaseService releaseService;

    @InjectMocks
    private DeploymentCompletedEventListener listener;

    @Test
    void delegatesDeploymentEventToReleaseService() {
        DeploymentCompletedEvent event = new DeploymentCompletedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "1.4.0",
                Instant.parse("2026-01-01T00:00:00Z")
        );

        listener.onDeploymentCompleted(event);

        then(releaseService).should().registerFromDeployment(event);
    }
}
