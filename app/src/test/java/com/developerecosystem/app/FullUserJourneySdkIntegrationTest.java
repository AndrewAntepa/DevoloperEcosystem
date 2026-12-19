package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.devpulse.sdk.DevPulseClient;
import com.developerecosystem.devpulse.sdk.ErrorLevel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FullUserJourneySdkIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void runsFullUserJourneyOverRealHttpWithDevPulseSdk() throws Exception {
        String email = "full-journey-" + UUID.randomUUID() + "@example.com";
        String password = "password123";

        // 1. Register and login through Core.
        ResponseEntity<JsonNode> register = restTemplate.postForEntity(
                "/api/v1/auth/register",
                jsonRequest(Map.of("email", email, "password", password), null),
                JsonNode.class
        );
        assertThat(register.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<JsonNode> login = restTemplate.postForEntity(
                "/api/v1/auth/login",
                jsonRequest(Map.of("email", email, "password", password), null),
                JsonNode.class
        );
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = requireBody(login).path("accessToken").asText();
        assertThat(token).isNotBlank();

        // 2. Create a DevVault project.
        ResponseEntity<JsonNode> projectResponse = restTemplate.exchange(
                "/api/v1/devvault/projects",
                HttpMethod.POST,
                jsonRequest(Map.of("name", "Full journey project"), token),
                JsonNode.class
        );
        assertThat(projectResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String projectId = requireBody(projectResponse).path("id").asText();
        assertThat(projectId).isNotBlank();

        // 3. Register an AppDock server and a successful deployment.
        ResponseEntity<JsonNode> serverResponse = restTemplate.exchange(
                "/api/v1/appdock/servers",
                HttpMethod.POST,
                jsonRequest(Map.of(
                        "name", "Full journey server",
                        "host", "journey.example.com",
                        "environment", "PROD"
                ), token),
                JsonNode.class
        );
        assertThat(serverResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String serverId = requireBody(serverResponse).path("id").asText();

        ResponseEntity<JsonNode> deploymentResponse = restTemplate.exchange(
                "/api/v1/appdock/deployments",
                HttpMethod.POST,
                jsonRequest(Map.of(
                        "serverId", serverId,
                        "projectId", projectId,
                        "version", "2.0.0",
                        "status", "SUCCESS"
                ), token),
                JsonNode.class
        );
        assertThat(deploymentResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // 4. SafeBox automatically receives the deployment event and registers a release.
        ResponseEntity<JsonNode> releasesResponse = restTemplate.exchange(
                "/api/v1/safebox/releases?projectId=" + projectId,
                HttpMethod.GET,
                getRequest(token),
                JsonNode.class
        );
        assertThat(releasesResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode releases = requireBody(releasesResponse);
        assertThat(releases.isArray()).isTrue();
        assertThat(releases.size()).isEqualTo(1);
        assertThat(releases.get(0).path("version").asText()).isEqualTo("2.0.0");
        assertThat(releases.get(0).path("projectId").asText()).isEqualTo(projectId);

        // 5. Create a DevPulse service and send an error via the real SDK over HTTP.
        ResponseEntity<JsonNode> serviceResponse = restTemplate.exchange(
                "/api/v1/devpulse/services",
                HttpMethod.POST,
                jsonRequest(Map.of(
                        "name", "Full journey service",
                        "projectId", projectId
                ), token),
                JsonNode.class
        );
        assertThat(serviceResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode service = requireBody(serviceResponse);
        String serviceId = service.path("id").asText();
        String apiKey = service.path("apiKey").asText();
        assertThat(serviceId).isNotBlank();
        assertThat(apiKey).isNotBlank();

        try (DevPulseClient sdk = DevPulseClient.builder()
                .baseUrl("http://localhost:" + port)
                .apiKey(apiKey)
                .timeout(Duration.ofSeconds(5))
                .build()) {
            assertThat(sdk.reportErrorSafely(
                    ErrorLevel.ERROR,
                    "Full journey failure",
                    "java.lang.IllegalStateException: journey boom"
            )).isTrue();
        }

        // 6. The error is visible through DevPulse and included in the DevVault overview.
        ResponseEntity<JsonNode> errorsResponse = restTemplate.exchange(
                "/api/v1/devpulse/services/" + serviceId + "/errors",
                HttpMethod.GET,
                getRequest(token),
                JsonNode.class
        );
        assertThat(errorsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode errors = requireBody(errorsResponse);
        assertThat(errors.size()).isEqualTo(1);
        assertThat(errors.get(0).path("message").asText()).isEqualTo("Full journey failure");
        assertThat(errors.get(0).path("level").asText()).isEqualTo("ERROR");

        ResponseEntity<JsonNode> overviewResponse = restTemplate.exchange(
                "/api/v1/devvault/projects/" + projectId + "/overview",
                HttpMethod.GET,
                getRequest(token),
                JsonNode.class
        );
        assertThat(overviewResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode overview = requireBody(overviewResponse);
        assertThat(overview.path("project").path("id").asText()).isEqualTo(projectId);
        assertThat(overview.path("monitoring").path("serviceCount").asLong()).isEqualTo(1);
        assertThat(overview.path("monitoring").path("errorCount").asLong()).isEqualTo(1);
    }

    private HttpEntity<Map<String, Object>> jsonRequest(Map<String, Object> body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return new HttpEntity<>(body, headers);
    }

    private HttpEntity<Void> getRequest(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private JsonNode requireBody(ResponseEntity<JsonNode> response) throws Exception {
        JsonNode body = response.getBody();
        if (body == null) {
            String raw = objectMapper.writeValueAsString(response);
            throw new AssertionError("Response body is empty: " + raw);
        }
        return body;
    }
}
