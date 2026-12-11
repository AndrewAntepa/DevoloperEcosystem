package com.developerecosystem.appdock.infrastructure.persistence;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.developerecosystem.appdock.infrastructure.persistence")
@EntityScan(basePackages = "com.developerecosystem.appdock.infrastructure.persistence")
public class AppDockPersistenceConfig {
}
