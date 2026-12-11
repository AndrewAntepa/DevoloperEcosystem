package com.developerecosystem.devpulse.infrastructure.persistence;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.developerecosystem.devpulse.infrastructure.persistence")
@EntityScan(basePackages = "com.developerecosystem.devpulse.infrastructure.persistence")
public class DevPulsePersistenceConfig {
}
