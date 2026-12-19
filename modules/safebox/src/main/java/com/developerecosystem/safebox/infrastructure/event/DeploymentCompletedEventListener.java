package com.developerecosystem.safebox.infrastructure.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.application.release.ReleaseService;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeploymentCompletedEventListener {

    private static final Logger LOG = LoggerFactory.getLogger(DeploymentCompletedEventListener.class);

    private final ReleaseService releaseService;

    public DeploymentCompletedEventListener(ReleaseService releaseService) {
        this.releaseService = releaseService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDeploymentCompleted(DeploymentCompletedEvent event) {
        try {
            releaseService.registerFromDeployment(event);
        } catch (RuntimeException exception) {
            LOG.error(
                    "Failed to register release for deployment {}",
                    event.deploymentId(),
                    exception
            );
        }
    }
}
