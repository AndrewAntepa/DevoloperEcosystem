package com.developerecosystem.devvault.infrastructure.persistence;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.developerecosystem.devvault.infrastructure.persistence")
@EntityScan(basePackages = "com.developerecosystem.devvault.infrastructure.persistence")
public class DevvaultPersistenceConfig {
}
