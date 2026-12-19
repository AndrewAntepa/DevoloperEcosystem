package com.developerecosystem.appdock.infrastructure.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;

import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class SpringDeploymentEventPublisherTest {

    private static final UUID DEPLOYMENT_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID SERVER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant DEPLOYED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @Test
    void publishesDeploymentCompletedEvent() {
        SpringDeploymentEventPublisher publisher =
                new SpringDeploymentEventPublisher(applicationEventPublisher);
        Deployment deployment = deployment(DeploymentStatus.SUCCESS);

        publisher.publish(deployment);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        then(applicationEventPublisher).should().publishEvent(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(DeploymentCompletedEvent.class);

        DeploymentCompletedEvent event = (DeploymentCompletedEvent) captor.getValue();
        assertThat(event.deploymentId()).isEqualTo(DEPLOYMENT_ID);
        assertThat(event.projectId()).isEqualTo(PROJECT_ID);
        assertThat(event.serverId()).isEqualTo(SERVER_ID);
        assertThat(event.ownerId()).isEqualTo(OWNER_ID);
        assertThat(event.version()).isEqualTo("1.4.0");
        assertThat(event.completedAt()).isEqualTo(DEPLOYED_AT);
    }

    @Test
    void doesNotPublishEventForFailedDeployment() {
        SpringDeploymentEventPublisher publisher =
                new SpringDeploymentEventPublisher(applicationEventPublisher);

        publisher.publish(deployment(DeploymentStatus.FAILED));

        then(applicationEventPublisher).shouldHaveNoInteractions();
    }

    private static Deployment deployment(DeploymentStatus status) {
        return new Deployment(
                DEPLOYMENT_ID,
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.4.0",
                status,
                DEPLOYED_AT
        );
    }
}
