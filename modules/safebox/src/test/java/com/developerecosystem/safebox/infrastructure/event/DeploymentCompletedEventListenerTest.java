package com.developerecosystem.safebox.infrastructure.event;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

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
        DeploymentCompletedEvent event = event();

        listener.onDeploymentCompleted(event);

        then(releaseService).should().registerFromDeployment(event);
    }

    @Test
    void swallowsReleaseRegistrationFailure() {
        DeploymentCompletedEvent event = event();
        willThrow(new IllegalStateException("database is unavailable"))
                .given(releaseService).registerFromDeployment(event);

        assertThatCode(() -> listener.onDeploymentCompleted(event))
                .doesNotThrowAnyException();

        then(releaseService).should().registerFromDeployment(event);
    }

    private static DeploymentCompletedEvent event() {
        return new DeploymentCompletedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "1.4.0",
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
