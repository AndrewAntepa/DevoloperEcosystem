package com.developerecosystem.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.developerecosystem")
public class DeveloperEcosystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeveloperEcosystemApplication.class, args);
    }
}
