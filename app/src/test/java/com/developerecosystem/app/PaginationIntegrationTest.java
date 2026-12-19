package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.developerecosystem.shared.pagination.PageQuery;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaginationIntegrationTest {

    private static final String CHECKSUM =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void normalizesPaginationParametersWithSafeDefaultsAndMaximumSize() {
        assertThat(PageQuery.of(null, null)).isEqualTo(new PageQuery(0, 20));
        assertThat(PageQuery.of(-5, 0)).isEqualTo(new PageQuery(0, 20));
        assertThat(PageQuery.of(2, 500)).isEqualTo(new PageQuery(2, 100));
        assertThat(PageQuery.of(1, 50)).isEqualTo(new PageQuery(1, 50));

        assertThatThrownBy(() -> new PageQuery(-1, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PageQuery(0, 101))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void paginatesLargeListsWhilePreservingArrayResponses() throws Exception {
        String email = "pagination-" + UUID.randomUUID() + "@example.com";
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
                        .content(json(Map.of("name", "Pagination project"))))
                .andExpect(status().isCreated())
                .andReturn();
        String projectId = read(projectResult).path("id").asText();

        MvcResult serviceResult = mockMvc.perform(post("/api/v1/devpulse/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Pagination service", "projectId", projectId))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode service = read(serviceResult);
        String serviceId = service.path("id").asText();
        String apiKey = service.path("apiKey").asText();

        for (int index = 0; index < 3; index++) {
            mockMvc.perform(post("/api/v1/devpulse/ingest/errors")
                            .header("X-API-Key", apiKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of(
                                    "level", "ERROR",
                                    "message", "Error " + index,
                                    "occurredAt", "2026-12-12T00:0" + index + ":00Z"
                            ))))
                    .andExpect(status().isCreated());
        }

        MvcResult serverResult = mockMvc.perform(post("/api/v1/appdock/servers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Pagination server",
                                "host", "pagination.example.com",
                                "environment", "PROD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String serverId = read(serverResult).path("id").asText();

        for (int index = 0; index < 3; index++) {
            mockMvc.perform(post("/api/v1/appdock/deployments")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of(
                                    "serverId", serverId,
                                    "projectId", projectId,
                                    "version", "1.0." + index,
                                    "status", "SUCCESS"
                            ))))
                    .andExpect(status().isCreated());

            mockMvc.perform(post("/api/v1/safebox/backups")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of(
                                    "projectId", projectId,
                                    "label", "Backup " + index,
                                    "storagePath", "/backups/" + index + ".tar.gz",
                                    "checksumSha256", CHECKSUM
                            ))))
                    .andExpect(status().isCreated());
        }

        // DevPulse errors
        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", serviceId)
                        .param("page", "0").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].message").value("Error 2"));
        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", serviceId)
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // AppDock deployments
        mockMvc.perform(get("/api/v1/appdock/deployments")
                        .param("projectId", projectId)
                        .param("page", "0").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/appdock/deployments")
                        .param("projectId", projectId)
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // SafeBox backups
        mockMvc.perform(get("/api/v1/safebox/backups")
                        .param("projectId", projectId)
                        .param("page", "0").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/safebox/backups")
                        .param("projectId", projectId)
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // SafeBox releases
        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .param("page", "0").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .param("page", "1").param("size", "2")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Size above the maximum is clamped to 100 instead of failing.
        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .param("size", "500")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
