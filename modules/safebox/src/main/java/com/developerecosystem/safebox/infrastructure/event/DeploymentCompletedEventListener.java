package com.developerecosystem.safebox.infrastructure.event;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.application.release.ReleaseService;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeploymentCompletedEventListener {

    private final ReleaseService releaseService;

    public DeploymentCompletedEventListener(ReleaseService releaseService) {
        this.releaseService = releaseService;
    }

    @EventListener
    public void onDeploymentCompleted(DeploymentCompletedEvent event) {
        releaseService.registerFromDeployment(event);
    }
}
