package com.raviranjan.os.account;

import com.jayway.jsonpath.JsonPath;
import com.raviranjan.os.ai.AiTextGenerator;
import com.raviranjan.os.service.EmailSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AI Studio: drafts are inert, acceptance is explicit, ownership holds, and the quota is enforced.
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase7;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "SPRING_DATASOURCE_USERNAME=sa",
        "SPRING_DATASOURCE_PASSWORD=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "app.seed.demo-content=false",
        "app.security.allow-default-jwt-secret=true",
        "app.bootstrap.admin.password=",
        "app.auth.expose-tokens-in-response=false",
        "app.media.root=target/test-media",
        "app.ai.daily-limit=3"
})
@AutoConfigureMockMvc
class AiStudioTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String PASSWORD = "CorrectHorse9";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailSender emailSender;

    @MockBean
    private AiTextGenerator generator;

    @BeforeEach
    void stubGenerator() {
        when(generator.isConfigured()).thenReturn(true);
        when(generator.generate(anyString(), anyString(), anyInt()))
                .thenReturn(new AiTextGenerator.Draft("Drafted text from the model.", "test-model", 120, 28));
    }

    // ------------------------------------------------------------------ helpers

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String activeUser() throws Exception {
        String email = unique("owner") + "@example.com";
        mockMvc.perform(post("/api/v1/account/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s"}
                                """.formatted(email, unique("owner"), PASSWORD)))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> to = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailSender, atLeastOnce()).send(to.capture(), anyString(), body.capture());
        String verification = null;
        List<String> recipients = to.getAllValues();
        List<String> bodies = body.getAllValues();
        for (int i = recipients.size() - 1; i >= 0; i--) {
            if (email.equalsIgnoreCase(recipients.get(i))) {
                Matcher m = TOKEN.matcher(bodies.get(i));
                assertTrue(m.find());
                verification = m.group(1);
                break;
            }
        }
        mockMvc.perform(post("/api/v1/account/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verification + "\"}"))
                .andExpect(status().isOk());

        MvcResult login = mockMvc.perform(post("/api/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(login.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private void writeProfile(String token) throws Exception {
        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"AI Owner","headline":"Backend engineer","bio":"Original bio.","location":"Pune"}
                                """))
                .andExpect(status().isOk());
    }

    private String draft(String token, String feature, String targetId) throws Exception {
        String body = targetId == null
                ? "{\"feature\":\"" + feature + "\"}"
                : "{\"feature\":\"" + feature + "\",\"targetId\":\"" + targetId + "\"}";
        MvcResult result = mockMvc.perform(post("/api/v1/me/ai/suggestions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("A draft does not touch the profile until it is accepted")
    void draftIsInertUntilAccepted() throws Exception {
        String token = activeUser();
        writeProfile(token);

        String suggestionId = draft(token, "PROFILE_BIO", null);

        // Still the original bio.
        mockMvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.bio").value("Original bio."));

        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/accept")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.bio").value("Drafted text from the model."));
    }

    @Test
    @DisplayName("Discarding a draft leaves the content untouched")
    void discardLeavesContentAlone() throws Exception {
        String token = activeUser();
        writeProfile(token);
        String suggestionId = draft(token, "PROFILE_HEADLINE", null);

        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/discard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISCARDED"));

        mockMvc.perform(get("/api/v1/me/profile").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.headline").value("Backend engineer"));
    }

    @Test
    @DisplayName("A project description draft applies only to the owner's own project")
    void projectDescriptionIsOwnerScoped() throws Exception {
        String token = activeUser();
        writeProfile(token);

        String projectId = JsonPath.read(mockMvc.perform(post("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"AI project","shortSummary":"Short","fullDescription":"Original"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        String suggestionId = draft(token, "PROJECT_DESCRIPTION", projectId);

        // Another owner cannot apply it.
        String other = activeUser();
        writeProfile(other);
        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/accept")
                        .header("Authorization", "Bearer " + other))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/accept")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/me/projects/" + projectId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.fullDescription").value("Drafted text from the model."));
    }

    @Test
    @DisplayName("The daily quota is enforced")
    void quotaIsEnforced() throws Exception {
        String token = activeUser();
        writeProfile(token);

        // app.ai.daily-limit=3 for this suite.
        draft(token, "PROFILE_BIO", null);
        draft(token, "PROFILE_BIO", null);
        draft(token, "PROFILE_BIO", null);

        mockMvc.perform(post("/api/v1/me/ai/suggestions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feature\":\"PROFILE_BIO\"}"))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(get("/api/v1/me/ai/usage").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.usedToday").value(3))
                .andExpect(jsonPath("$.data.dailyLimit").value(3));
    }

    @Test
    @DisplayName("An unknown feature, a missing profile and unconfigured AI are refused clearly")
    void guardRails() throws Exception {
        String token = activeUser();

        // No profile content yet: nothing to draft from.
        mockMvc.perform(post("/api/v1/me/ai/suggestions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feature\":\"PROFILE_BIO\"}"))
                .andExpect(status().isBadRequest());

        writeProfile(token);

        mockMvc.perform(post("/api/v1/me/ai/suggestions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feature\":\"WRITE_MY_ESSAY\"}"))
                .andExpect(status().isBadRequest());

        when(generator.isConfigured()).thenReturn(false);
        mockMvc.perform(post("/api/v1/me/ai/suggestions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feature\":\"PROFILE_BIO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A decided suggestion cannot be decided again")
    void decisionsAreFinal() throws Exception {
        String token = activeUser();
        writeProfile(token);
        String suggestionId = draft(token, "PROFILE_BIO", null);

        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/accept")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/me/ai/suggestions/" + suggestionId + "/discard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("AI Studio is closed to anonymous callers")
    void requiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/me/ai/suggestions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/ai/usage")).andExpect(status().isUnauthorized());
    }
}
