package com.developerecosystem.appdock.infrastructure.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.deployment.DeploymentEventPublisher;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SpringDeploymentEventPublisher implements DeploymentEventPublisher {

    private final ApplicationEventPublisher eventPublisher;

    public SpringDeploymentEventPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void publish(Deployment deployment) {
        if (deployment.status() != DeploymentStatus.SUCCESS) {
            return;
        }

        eventPublisher.publishEvent(new DeploymentCompletedEvent(
                deployment.id(),
                deployment.projectId(),
                deployment.serverId(),
                deployment.ownerId(),
                deployment.version(),
                deployment.deployedAt()
        ));
    }
}
