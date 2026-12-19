package com.developerecosystem.app;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevVaultNotesSafeBoxPatchNoteIntegrationTest {

    private static final String CHECKSUM =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void managesProjectNotesWithTypeFilterAndOwnerIsolation() throws Exception {
        TestUser owner = registerAndLogin("notes-owner");
        TestUser attacker = registerAndLogin("notes-attacker");
        String projectId = createProject(owner.token(), "Notes project");
        String attackerProjectId = createProject(attacker.token(), "Attacker project");

        MvcResult createResult = mockMvc.perform(post(
                                "/api/v1/devvault/projects/{projectId}/notes",
                                projectId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "type", "ADR",
                                "title", "Use modular monolith",
                                "content", "Decision content"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ADR"))
                .andExpect(jsonPath("$.ownerId").value(owner.id()))
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andReturn();
        String noteId = read(createResult).path("id").asText();

        mockMvc.perform(get("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Use modular monolith"));

        mockMvc.perform(get("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .param("type", "ADR")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .param("type", "NOTE")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(put(
                                "/api/v1/devvault/projects/{projectId}/notes/{noteId}",
                                projectId,
                                noteId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "type", "DOC",
                                "title", "Updated architecture",
                                "content", "Updated content"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DOC"))
                .andExpect(jsonPath("$.title").value("Updated architecture"));

        // Foreign user and foreign project path cannot read or modify the note.
        mockMvc.perform(get("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "type", "NOTE",
                                "title", "Injected",
                                "content", "Injected content"
                        ))))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(
                                "/api/v1/devvault/projects/{projectId}/notes/{noteId}",
                                attackerProjectId,
                                noteId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "type", "NOTE",
                                "title", "Hijacked",
                                "content", "Hijacked content"
                        ))))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(
                                "/api/v1/devvault/projects/{projectId}/notes/{noteId}",
                                projectId,
                                noteId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token())))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(
                                "/api/v1/devvault/projects/{projectId}/notes/{noteId}",
                                projectId,
                                noteId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/devvault/projects/{projectId}/notes", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void createsReleaseAndUpdatesPatchNoteIncludingAutoCreatedRelease() throws Exception {
        TestUser owner = registerAndLogin("release-notes-owner");
        TestUser attacker = registerAndLogin("release-notes-attacker");
        String projectId = createProject(owner.token(), "Release project");
        String attackerProjectId = createProject(attacker.token(), "Attacker release project");

        MvcResult serverResult = mockMvc.perform(post("/api/v1/appdock/servers")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Release server",
                                "host", "release.example.com",
                                "environment", "PROD"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String serverId = read(serverResult).path("id").asText();

        mockMvc.perform(post("/api/v1/appdock/deployments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "serverId", serverId,
                                "projectId", projectId,
                                "version", "1.2.0",
                                "status", "SUCCESS"
                        ))))
                .andExpect(status().isCreated());

        MvcResult releasesResult = mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].summary").value(nullValue()))
                .andReturn();
        String autoReleaseId = read(releasesResult).get(0).path("id").asText();

        mockMvc.perform(put(
                                "/api/v1/safebox/releases/{releaseId}/patch-note",
                                autoReleaseId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "summary", "Release summary",
                                "newFeatures", "Feature A",
                                "bugFixes", "Fix B",
                                "knownIssues", "Issue C"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Release summary"))
                .andExpect(jsonPath("$.newFeatures").value("Feature A"))
                .andExpect(jsonPath("$.bugFixes").value("Fix B"))
                .andExpect(jsonPath("$.knownIssues").value("Issue C"));

        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].summary").value("Release summary"))
                .andExpect(jsonPath("$[0].knownIssues").value("Issue C"));

        mockMvc.perform(put(
                                "/api/v1/safebox/releases/{releaseId}/patch-note",
                                autoReleaseId
                        )
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("summary", "Hijacked"))))
                .andExpect(status().isNotFound());

        MvcResult backupResult = mockMvc.perform(post("/api/v1/safebox/backups")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "projectId", projectId,
                                "label", "Release backup",
                                "storagePath", "/backups/release.tar.gz",
                                "checksumSha256", CHECKSUM
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String backupId = read(backupResult).path("id").asText();

        mockMvc.perform(post("/api/v1/safebox/releases")
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "version", "2.0.0",
                                "projectId", projectId,
                                "backupId", backupId,
                                "summary", "Manual release",
                                "newFeatures", "New UI",
                                "bugFixes", "Stability",
                                "knownIssues", "None"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value("2.0.0"))
                .andExpect(jsonPath("$.projectId").value(projectId))
                .andExpect(jsonPath("$.backupId").value(backupId))
                .andExpect(jsonPath("$.deploymentId").value(nullValue()))
                .andExpect(jsonPath("$.summary").value("Manual release"));

        mockMvc.perform(post("/api/v1/safebox/releases")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "version", "2.0.1",
                                "projectId", projectId
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/safebox/releases")
                        .header(HttpHeaders.AUTHORIZATION, bearer(attacker.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "version", "2.0.1",
                                "projectId", attackerProjectId,
                                "backupId", backupId
                        ))))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/safebox/releases")
                        .param("projectId", projectId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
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
}
