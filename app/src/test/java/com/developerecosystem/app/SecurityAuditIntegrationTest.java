package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(SecurityAuditIntegrationTest.FailingController.class)
class SecurityAuditIntegrationTest {

    private static final String JWT_SECRET = "test-only-jwt-secret-0123456789abcdef0123456789abcdef";
    private static final String CHECKSUM =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void preventsIdorAcrossModulesAndForeignProjectReferences() throws Exception {
        TestUser owner = registerAndLogin("idor-owner");
        TestUser attacker = registerAndLogin("idor-attacker");

        String projectId = createProject(owner.token(), "Owner project");
        CreatedService service = createService(owner.token(), "Owner service", projectId);
        String serverId = createServer(owner.token(), "Owner server");
        createDeployment(owner.token(), serverId, projectId, "1.0.0");
        createBackup(owner.token(), projectId, "Owner backup");

        // DevVault: read, overview, update and delete of a foreign project.
        mockMvc.perform(get("/api/v1/devvault/projects/{id}", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/devvault/projects/{id}/overview", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/devvault/projects/{id}", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "hijacked"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/devvault/projects/{id}", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/devvault/projects")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // DevPulse: foreign service errors, key management and project binding.
        mockMvc.perform(get("/api/v1/devpulse/services/{id}/errors", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/devpulse/services/{id}/rotate-key", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/devpulse/services/{id}/revoke-key", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/devpulse/services")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Foreign project service", "projectId", projectId))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/devpulse/services")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // AppDock: foreign server and foreign project binding.
        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "projectId", projectId,
                                "version", "1.0.1",
                                "status", "SUCCESS"
                        ))))
                .andExpect(status().isNotFound());
        String attackerServerId = createServer(attacker.token(), "Attacker server");
        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", attackerServerId,
                                "projectId", projectId,
                                "version", "1.0.1",
                                "status", "SUCCESS"
                        ))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/appdock/deployments")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // SafeBox: foreign project binding and filtered lists.
        mockMvc.perform(post("/api/v1/safebox/backups")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "projectId", projectId,
                                "label", "Attacker backup",
                                "storagePath", "/backups/attacker.tar.gz",
                                "checksumSha256", CHECKSUM
                        ))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/safebox/backups")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Owner backup"))))
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Owner still sees own resources.
        mockMvc.perform(get("/api/v1/safebox/backups")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void rejectsForgedAndExpiredJwtTokens() throws Exception {
        String expired = token(JWT_SECRET, Instant.now().minus(Duration.ofHours(2)),
                Instant.now().minus(Duration.ofHours(1)));
        String forged = token("another-secret-0123456789abcdef0123456789abcdef",
                Instant.now(), Instant.now().plus(Duration.ofHours(1)));

        for (String token : new String[]{expired, forged, "malformed-token"}) {
            mockMvc.perform(get("/api/v1/devvault/projects")
                            .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    void rotatesAndRevokesApiKeys() throws Exception {
        TestUser owner = registerAndLogin("apikey-owner");
        String projectId = createProject(owner.token(), "API key project");
        CreatedService service = createService(owner.token(), "API key service", projectId);

        ingestError(service.apiKey(), "first error").andExpect(status().isCreated());

        MvcResult rotateResult = mockMvc.perform(
                        post("/api/v1/devpulse/services/{id}/rotate-key", service.id())
                                .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiKey").isNotEmpty())
                .andReturn();
        String rotatedKey = read(rotateResult).path("apiKey").asText();
        assertThat(rotatedKey).isNotEqualTo(service.apiKey());

        ingestError(service.apiKey(), "old key after rotation").andExpect(status().isUnauthorized());
        ingestError(rotatedKey, "new key after rotation").andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/devpulse/services/{id}/revoke-key", service.id())
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isNoContent());

        ingestError(rotatedKey, "revoked key").andExpect(status().isUnauthorized());
    }

    @Test
    void doesNotLeakStackTraceOrInternalDetailsOnUnhandledErrors() throws Exception {
        TestUser user = registerAndLogin("error-owner");

        MvcResult result = mockMvc.perform(get("/api/v1/security-test/fail")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user.token())))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.title").value("Internal server error"))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body)
                .doesNotContain("secret SQL")
                .doesNotContain("password=topsecret")
                .doesNotContain("IllegalStateException")
                .doesNotContain("java.")
                .doesNotContain("trace");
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
        return new TestUser(
                id,
                read(loginResult).path("accessToken").asText()
        );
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
                                "host", "server.example.com",
                                "environment", "PROD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        return read(result).path("id").asText();
    }

    private void createDeployment(String token, String serverId, String projectId, String version)
            throws Exception {
        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "projectId", projectId,
                                "version", version,
                                "status", "SUCCESS"
                        ))))
                .andExpect(status().isCreated());
    }

    private void createBackup(String token, String projectId, String label) throws Exception {
        mockMvc.perform(post("/api/v1/safebox/backups")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "projectId", projectId,
                                "label", label,
                                "storagePath", "/backups/owner.tar.gz",
                                "checksumSha256", CHECKSUM
                        ))))
                .andExpect(status().isCreated());
    }

    private static String token(String secret, Instant issuedAt, Instant expiresAt) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("email", "token@example.com")
                .claim("role", "USER")
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private static String bearer(String token) {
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

    @RestController
    static class FailingController {

        @GetMapping("/api/v1/security-test/fail")
        public void fail() {
            throw new IllegalStateException("secret SQL select password=topsecret");
        }
    }
}
