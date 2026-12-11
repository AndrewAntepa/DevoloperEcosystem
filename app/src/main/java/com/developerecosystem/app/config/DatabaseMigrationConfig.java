package com.developerecosystem.app.config;

import java.io.IOException;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

@Configuration
public class DatabaseMigrationConfig {

    private static final List<String> MODULE_SCHEMAS = List.of("devvault", "devpulse", "appdock", "safebox");

    @Bean
    public FlywayMigrationStrategy moduleFlywayMigrationStrategy(
            DataSource dataSource,
            Environment environment
    ) {
        return coreFlyway -> {
            coreFlyway.migrate();
            MODULE_SCHEMAS.stream()
                    .filter(module -> isModuleEnabled(environment, module))
                    .forEach(module -> migrateModule(dataSource, module));
        };
    }

    private static boolean isModuleEnabled(Environment environment, String module) {
        return environment.getProperty(
                "ecosystem.modules." + module + ".enabled",
                Boolean.class,
                true
        );
    }

    private static void migrateModule(DataSource dataSource, String module) {
        if (!hasMigrations(module)) {
            return;
        }

        Flyway.configure()
                .dataSource(dataSource)
                .schemas(module)
                .defaultSchema(module)
                .locations("classpath:db/migration/" + module)
                .createSchemas(true)
                .load()
                .migrate();
    }

    private static boolean hasMigrations(String module) {
        try {
            Resource[] migrations = new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:db/migration/" + module + "/*.sql");
            return migrations.length > 0;
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Unable to resolve Flyway migrations for module '%s'".formatted(module),
                    exception
            );
        }
    }
}
