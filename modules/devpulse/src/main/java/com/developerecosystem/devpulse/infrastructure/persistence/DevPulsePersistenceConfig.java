package com.developerecosystem.devpulse.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.developerecosystem.devpulse.infrastructure.persistence")
@EntityScan(basePackages = "com.developerecosystem.devpulse.infrastructure.persistence")
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DevPulsePersistenceConfig {
}
