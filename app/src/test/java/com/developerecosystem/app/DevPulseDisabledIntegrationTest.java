package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "ecosystem.modules.devpulse.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevPulseDisabledIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void startsWithoutDevPulseAndKeepsDevVaultOverviewWorking() throws Exception {
        assertThat(applicationContext.getBeanNamesForType(MonitoringSummaryApi.class)).isEmpty();

        String email = "disabled-" + UUID.randomUUID() + "@example.com";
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
                        .content(json(Map.of("name", "Project without DevPulse"))))
                .andExpect(status().isCreated())
                .andReturn();
        String projectId = read(projectResult).path("id").asText();

        mockMvc.perform(get("/api/v1/devvault/projects/{id}/overview", projectId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project.id").value(projectId))
                .andExpect(jsonPath("$.monitoring").doesNotExist());

        MvcResult modulesResult = mockMvc.perform(get("/api/v1/core/modules")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode modules = read(modulesResult);

        assertThat(moduleEnabled(modules, "devvault")).isTrue();
        assertThat(moduleEnabled(modules, "devpulse")).isFalse();
    }

    private boolean moduleEnabled(JsonNode modules, String name) {
        for (JsonNode module : modules) {
            if (name.equals(module.path("name").asText())) {
                return module.path("enabled").asBoolean();
            }
        }
        throw new AssertionError("Module '%s' is missing from the registry".formatted(name));
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode read(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
