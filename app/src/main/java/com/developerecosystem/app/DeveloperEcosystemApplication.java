package com.developerecosystem.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(
        scanBasePackages = "com.developerecosystem",
        exclude = UserDetailsServiceAutoConfiguration.class
)
public class DeveloperEcosystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(DeveloperEcosystemApplication.class, args);
    }
}
