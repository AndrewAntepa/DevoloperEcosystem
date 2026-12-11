package com.developerecosystem.appdock.application.deployment;

import com.developerecosystem.appdock.domain.deployment.Deployment;

public interface DeploymentEventPublisher {

    void publish(Deployment deployment);
}
