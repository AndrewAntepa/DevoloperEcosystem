package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.developerecosystem.appdock.application.deployment.DeploymentService;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AppDockSafeBoxIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DeploymentService deploymentService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void createsReleaseOnlyForCommittedSuccessfulDeployments() throws Exception {
        String email = "release-flow-" + UUID.randomUUID() + "@example.com";
        String password = "password123";

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isCreated())
                .andReturn();
        String ownerId = read(registerResult).path("id").asText();

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        String token = read(loginResult).path("accessToken").asText();

        MvcResult projectResult = mockMvc.perform(post("/api/v1/devvault/projects")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Release flow project"))))
                .andExpect(status().isCreated())
                .andReturn();
        String projectId = read(projectResult).path("id").asText();

        MvcResult serverResult = mockMvc.perform(post("/api/v1/appdock/servers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Release flow server",
                                "host", "release.example.com",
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
                                "version", "0.9.0",
                                "status", "FAILED"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        transactionTemplate.executeWithoutResult(transactionStatus -> {
            deploymentService.create(
                    UUID.fromString(ownerId),
                    UUID.fromString(serverId),
                    UUID.fromString(projectId),
                    "0.9.1",
                    DeploymentStatus.SUCCESS
            );
            transactionStatus.setRollbackOnly();
        });

        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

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

        MvcResult releasesResult = mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].version").value("1.0.0"))
                .andReturn();
        JsonNode releases = read(releasesResult);
        assertThat(releases.get(0).path("projectId").asText()).isEqualTo(projectId);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
