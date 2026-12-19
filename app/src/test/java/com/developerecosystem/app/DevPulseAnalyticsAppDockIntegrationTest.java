package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevPulseAnalyticsAppDockIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void filtersGroupsAndAggregatesDevPulseErrorsWithOwnerIsolation() throws Exception {
        TestUser owner = registerAndLogin("analytics-owner");
        TestUser attacker = registerAndLogin("analytics-attacker");
        String projectId = createProject(owner.token(), "Analytics project");
        CreatedService service = createService(owner.token(), "Analytics service", projectId);

        ingestError(service.apiKey(), "ERROR", "Database   unavailable",
                "java.sql.SQLException: down\n\tat A.b(A.java:1)",
                "2026-02-01T10:00:00Z").andExpect(status().isCreated());
        ingestError(service.apiKey(), "ERROR", "Database unavailable",
                "java.sql.SQLException: down\n\tat C.d(C.java:9)",
                "2026-02-01T11:00:00Z").andExpect(status().isCreated());
        ingestError(service.apiKey(), "WARN", "Slow request", null,
                "2026-02-02T10:00:00Z").andExpect(status().isCreated());

        MvcResult allErrors = mockMvc.perform(get(
                                "/api/v1/devpulse/services/{id}/errors",
                                service.id()
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].message").value("Slow request"))
                .andReturn();
        assertThat(read(allErrors).get(0).path("fingerprint").asText())
                .hasSize(64)
                .matches("[0-9a-f]{64}");

        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", service.id())
                        .param("level", "ERROR")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", service.id())
                        .param("from", "2026-02-01T10:30:00Z")
                        .param("to", "2026-02-01T12:00:00Z")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].message").value("Database unavailable"));

        MvcResult groupsResult = mockMvc.perform(get(
                                "/api/v1/devpulse/services/{id}/error-groups",
                                service.id()
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        JsonNode groups = read(groupsResult);
        JsonNode repeated = null;
        for (JsonNode group : groups) {
            if (group.path("count").asLong() == 2) {
                repeated = group;
            }
        }
        assertThat(repeated).isNotNull();
        assertThat(repeated.path("level").asText()).isEqualTo("ERROR");
        assertThat(repeated.path("fingerprint").asText()).hasSize(64);
        assertThat(repeated.path("firstSeenAt").asText()).isEqualTo("2026-02-01T10:00:00Z");
        assertThat(repeated.path("lastSeenAt").asText()).isEqualTo("2026-02-01T11:00:00Z");

        mockMvc.perform(get("/api/v1/devpulse/services/{id}/stats", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalErrors").value(3))
                .andExpect(jsonPath("$.uniqueGroups").value(2))
                .andExpect(jsonPath("$.countsByLevel.ERROR").value(2))
                .andExpect(jsonPath("$.countsByLevel.WARN").value(1));

        mockMvc.perform(get("/api/v1/devpulse/services/{id}/stats", service.id())
                        .param("from", "2026-02-02T00:00:00Z")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalErrors").value(1))
                .andExpect(jsonPath("$.uniqueGroups").value(1))
                .andExpect(jsonPath("$.countsByLevel.WARN").value(1))
                .andExpect(jsonPath("$.countsByLevel.ERROR").value(0));

        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/devpulse/services/{id}/error-groups", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/devpulse/services/{id}/stats", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
    }

    @Test
    void storesDeploymentLogAndPreviousDeploymentWithOwnerIsolation() throws Exception {
        TestUser owner = registerAndLogin("appdock-owner");
        TestUser attacker = registerAndLogin("appdock-attacker");
        String serverId = createServer(owner.token(), "Owner server");
        String attackerServerId = createServer(attacker.token(), "Attacker server");

        MvcResult firstResult = mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "version", "1.0.0",
                                "status", "SUCCESS",
                                "logOutput", "manual deployment log"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.logOutput").value("manual deployment log"))
                .andExpect(jsonPath("$.previousDeploymentId").value(
                        org.hamcrest.Matchers.nullValue()
                ))
                .andReturn();
        String firstDeploymentId = read(firstResult).path("id").asText();

        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "version", "1.0.1",
                                "status", "ROLLED_BACK",
                                "previousDeploymentId", firstDeploymentId
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.previousDeploymentId").value(firstDeploymentId))
                .andExpect(jsonPath("$.logOutput").value(org.hamcrest.Matchers.containsString(
                        "Metadata-only deployment"
                )));

        mockMvc.perform(get("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", attackerServerId,
                                "version", "1.0.2",
                                "status", "SUCCESS",
                                "previousDeploymentId", firstDeploymentId
                        ))))
                .andExpect(status().isNotFound());
    }

    private ResultActions ingestError(
            String apiKey,
            String level,
            String message,
            String stackTrace,
            String occurredAt
    ) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("level", level);
        body.put("message", message);
        body.put("occurredAt", occurredAt);
        if (stackTrace != null) {
            body.put("stackTrace", stackTrace);
        }
        return mockMvc.perform(post("/api/v1/devpulse/ingest/errors")
                .header("X-API-Key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private TestUser registerAndLogin(String prefix) throws Exception {
        String email = prefix + "-" + UUID.randomUUID() + "@example.com";
        String password = "password123";

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isCreated())
                .andReturn();
        String id = read(registerResult).path("id").asText();

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return new TestUser(id, read(loginResult).path("accessToken").asText());
    }

    private String createProject(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/devvault/projects")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name))))
                .andExpect(status().isCreated())
                .andReturn();
        return read(result).path("id").asText();
    }

    private CreatedService createService(String token, String name, String projectId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/devpulse/services")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "projectId", projectId))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode body = read(result);
        return new CreatedService(body.path("id").asText(), body.path("apiKey").asText());
    }

    private String createServer(String token, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/appdock/servers")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", name,
                                "host", "analytics.example.com",
                                "environment", "PROD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return read(result).path("id").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private record TestUser(String id, String token) {
    }

    private record CreatedService(String id, String apiKey) {
    }
}
