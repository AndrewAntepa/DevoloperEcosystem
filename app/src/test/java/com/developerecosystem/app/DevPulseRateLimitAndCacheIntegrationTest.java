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

@SpringBootTest(properties = "ecosystem.devpulse.ingest-rate-limit-per-minute=2")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevPulseRateLimitAndCacheIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rateLimitsIngestAndEvictsCachedOverview() throws Exception {
        String email = "rate-limit-" + UUID.randomUUID() + "@example.com";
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
                        .content(json(Map.of("name", "Rate limit project"))))
                .andExpect(status().isCreated())
                .andReturn();
        String projectId = read(projectResult).path("id").asText();

        MvcResult serviceResult = mockMvc.perform(post("/api/v1/devpulse/services")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Rate limited service", "projectId", projectId))))
                .andExpect(status().isCreated())
                .andReturn();
        String apiKey = read(serviceResult).path("apiKey").asText();
        assertThat(apiKey).isNotBlank();

        overview(token, projectId, 0);

        ingestError(apiKey, "first").andExpect(status().isCreated());
        overview(token, projectId, 1);

        ingestError(apiKey, "second").andExpect(status().isCreated());
        overview(token, projectId, 2);

        ingestError(apiKey, "third")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.title").value("Too Many Requests"));

        overview(token, projectId, 2);
    }

    private ResultActions ingestError(String apiKey, String message) throws Exception {
        return mockMvc.perform(post("/api/v1/devpulse/ingest/errors")
                .header("X-API-Key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                        "level", "ERROR",
                        "message", message,
                        "occurredAt", "2026-12-12T00:00:00Z"
                ))));
    }

    private void overview(String token, String projectId, int expectedErrorCount) throws Exception {
        mockMvc.perform(get("/api/v1/devvault/projects/{id}/overview", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.id").value(projectId))
                .andExpect(jsonPath("$.monitoring.serviceCount").value(1))
                .andExpect(jsonPath("$.monitoring.errorCount").value(expectedErrorCount));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
