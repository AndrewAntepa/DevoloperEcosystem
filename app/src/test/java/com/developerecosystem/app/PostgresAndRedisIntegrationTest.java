package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.developerecosystem.devpulse.application.service.IngestRateLimiter;
import com.developerecosystem.devpulse.infrastructure.ratelimit.RedisIngestRateLimiter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(properties = "ecosystem.devpulse.ingest-rate-limit-per-minute=2")
@AutoConfigureMockMvc
class PostgresAndRedisIntegrationTest {

    private static final String CHECKSUM =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("developer_ecosystem")
                    .withUsername("devecosystem")
                    .withPassword("devecosystem");

    @Container
    static final GenericContainer<?> REDIS =
            new GenericContainer<>("redis:7-alpine")
                    .withExposedPorts(6379)
                    .waitingFor(Wait.forListeningPort());

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private IngestRateLimiter rateLimiter;

    @Test
    void migratesPostgresSchemasAndUsesRedisForRateLimitingAndCache() throws Exception {
        assertThat(rateLimiter).isInstanceOf(RedisIngestRateLimiter.class);

        assertCoreAndModuleMigrationsRan();
        assertCompositeIndexesExist();

        String email = "pg-redis-" + UUID.randomUUID() + "@example.com";
        String password = "password123";

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        String token = read(loginResult).path("accessToken").asText();

        MvcResult projectResult = mockMvc.perform(post("/api/v1/devvault/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Postgres project"))))
                .andExpect(status().isCreated())
                .andReturn();
        String projectId = read(projectResult).path("id").asText();

        MvcResult serviceResult = mockMvc.perform(post("/api/v1/devpulse/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Postgres service", "projectId", projectId))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode service = read(serviceResult);
        String serviceId = service.path("id").asText();
        String apiKey = service.path("apiKey").asText();

        mockMvc.perform(get("/api/v1/devvault/projects/{id}/overview", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monitoring.serviceCount").value(1))
                .andExpect(jsonPath("$.monitoring.errorCount").value(0));
        assertThat(redisTemplate.keys("monitoringSummary*")).isNotEmpty();

        ingestError(apiKey, "first error").andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/devvault/projects/{id}/overview", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monitoring.errorCount").value(1));

        ingestError(apiKey, "second error").andExpect(status().isCreated());
        ingestError(apiKey, "third error")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
        assertThat(redisTemplate.opsForValue().get("devpulse:ingest-rate:" + serviceId))
                .isEqualTo("3");

        MvcResult serverResult = mockMvc.perform(post("/api/v1/appdock/servers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Postgres server",
                                "host", "pg.example.com",
                                "environment", "PROD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String serverId = read(serverResult).path("id").asText();

        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "projectId", projectId,
                                "version", "1.0.0",
                                "status", "SUCCESS"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].version").value("1.0.0"));

        mockMvc.perform(post("/api/v1/safebox/backups")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "projectId", projectId,
                                "label", "Postgres backup",
                                "storagePath", "/backups/postgres.tar.gz",
                                "checksumSha256", CHECKSUM
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/safebox/backups")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        assertThat(count("core.users")).isEqualTo(1);
        assertThat(count("devvault.projects")).isEqualTo(1);
        assertThat(count("devpulse.monitored_services")).isEqualTo(1);
        assertThat(count("devpulse.error_events")).isEqualTo(2);
        assertThat(count("appdock.servers")).isEqualTo(1);
        assertThat(count("appdock.deployments")).isEqualTo(1);
        assertThat(count("safebox.backups")).isEqualTo(1);
        assertThat(count("safebox.releases")).isEqualTo(1);
    }

    private void assertCoreAndModuleMigrationsRan() {
        assertThat(maxMigrationVersion("core")).isEqualTo("1");
        assertThat(maxMigrationVersion("devvault")).isEqualTo("3");
        assertThat(maxMigrationVersion("devpulse")).isEqualTo("3");
        assertThat(maxMigrationVersion("appdock")).isEqualTo("3");
        assertThat(maxMigrationVersion("safebox")).isEqualTo("3");
    }

    private String maxMigrationVersion(String schema) {
        return jdbcTemplate.queryForObject(
                "SELECT max(version) FROM " + schema + ".flyway_schema_history WHERE success = true",
                String.class
        );
    }

    private void assertCompositeIndexesExist() {
        assertThat(indexExists("devvault", "ix_devvault_projects_owner_created")).isTrue();
        assertThat(indexExists("devvault", "ix_devvault_project_notes_owner_project_updated")).isTrue();
        assertThat(indexExists("devpulse", "ix_devpulse_monitored_services_owner_created")).isTrue();
        assertThat(indexExists("devpulse", "ix_devpulse_error_events_service_fingerprint_occurred"))
                .isTrue();
        assertThat(indexExists("appdock", "ix_appdock_deployments_owner_deployed")).isTrue();
        assertThat(indexExists("appdock", "ix_appdock_deployments_previous_id")).isTrue();
        assertThat(indexExists("appdock", "ix_appdock_deployments_owner_project_deployed")).isTrue();
        assertThat(indexExists("safebox", "ix_safebox_backups_owner_created")).isTrue();
        assertThat(indexExists("safebox", "ix_safebox_releases_owner_released")).isTrue();
    }

    private boolean indexExists(String schema, String indexName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM pg_indexes WHERE schemaname = ? AND indexname = ?",
                Integer.class,
                schema,
                indexName
        );
        return count != null && count > 0;
    }

    private long count(String qualifiedTable) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM " + qualifiedTable,
                Long.class
        );
        return count == null ? 0 : count;
    }

    private org.springframework.test.web.servlet.ResultActions ingestError(String apiKey, String message)
            throws Exception {
        return mockMvc.perform(post("/api/v1/devpulse/ingest/errors")
                .header("X-API-Key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                        "level", "ERROR",
                        "message", message,
                        "occurredAt", "2026-12-12T00:00:00Z"
                ))));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
