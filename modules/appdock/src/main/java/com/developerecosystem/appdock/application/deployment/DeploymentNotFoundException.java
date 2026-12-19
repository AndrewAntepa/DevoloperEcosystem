package com.developerecosystem.appdock.application.deployment;

import java.util.UUID;

public class DeploymentNotFoundException extends RuntimeException {

    public DeploymentNotFoundException(UUID deploymentId) {
        super("Deployment with id '%s' was not found".formatted(deploymentId));
    }
}
