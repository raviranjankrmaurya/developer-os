package com.raviranjan.os.account;

import com.jayway.jsonpath.JsonPath;
import com.raviranjan.os.service.EmailSender;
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
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * The isolation tests the specification calls critical, exercised end to end through the real
 * filter chain, service layer and database: registration, verification, sign-in, ownership and
 * cross-user access.
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase2;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "SPRING_DATASOURCE_USERNAME=sa",
        "SPRING_DATASOURCE_PASSWORD=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "app.seed.demo-content=false",
        "app.security.allow-default-jwt-secret=true",
        "app.bootstrap.admin.password=",
        "app.auth.expose-tokens-in-response=false"
})
@AutoConfigureMockMvc
class MultiUserIsolationTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailSender emailSender;

    // ------------------------------------------------------------------ helpers

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String register(String email, String username, String password) throws Exception {
        mockMvc.perform(post("/api/v1/account/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s","displayName":"Test Owner"}
                                """.formatted(email, username, password)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.data.emailVerified").value(false));
        return verificationTokenFor(email);
    }

    private String verificationTokenFor(String email) {
        ArgumentCaptor<String> to = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailSender, atLeastOnce()).send(to.capture(), org.mockito.ArgumentMatchers.anyString(), body.capture());
        List<String> recipients = to.getAllValues();
        List<String> bodies = body.getAllValues();
        for (int i = recipients.size() - 1; i >= 0; i--) {
            if (email.equalsIgnoreCase(recipients.get(i))) {
                Matcher m = TOKEN.matcher(bodies.get(i));
                assertTrue(m.find(), "verification email should contain a token");
                return m.group(1);
            }
        }
        throw new AssertionError("no verification email was sent to " + email);
    }

    private void verifyEmail(String token) throws Exception {
        mockMvc.perform(post("/api/v1/account/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailVerified").value(true));
    }

    private MvcResult loginRaw(String email, String password, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/api/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    private String accessToken(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private String refreshToken(MvcResult result) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.refreshToken");
    }

    /** Registers, verifies and signs in. Returns the access token. */
    private String activeUser(String email, String username, String password) throws Exception {
        verifyEmail(register(email, username, password));
        return accessToken(loginRaw(email, password, 200));
    }

    private String createProject(String accessToken, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","shortSummary":"Summary","fullDescription":"Description"}
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("An unverified account cannot sign in, and can once it verifies")
    void verificationGatesSignIn() throws Exception {
        String email = unique("verify") + "@example.com";
        String password = "CorrectHorse9";
        String token = register(email, unique("verify"), password);

        loginRaw(email, password, 401);

        verifyEmail(token);
        loginRaw(email, password, 200);
    }

    @Test
    @DisplayName("User A cannot read, edit or delete user B's project")
    void crossUserAccessIsDenied() throws Exception {
        String password = "CorrectHorse9";
        String tokenA = activeUser(unique("alice") + "@example.com", unique("alice"), password);
        String projectId = createProject(tokenA, "Alice private project");

        String tokenB = activeUser(unique("bob") + "@example.com", unique("bob"), password);

        // Read, update and delete must all behave as if the row did not exist.
        mockMvc.perform(get("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Hijacked","shortSummary":"x","fullDescription":"y"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // A still owns an untouched project.
        mockMvc.perform(get("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Alice private project"));
    }

    @Test
    @DisplayName("Each owner's project list contains only their own projects")
    void listingIsScopedToTheCaller() throws Exception {
        String password = "CorrectHorse9";
        String tokenA = activeUser(unique("owner") + "@example.com", unique("owner"), password);
        createProject(tokenA, "Only mine");
        createProject(tokenA, "Also mine");

        String tokenB = activeUser(unique("other") + "@example.com", unique("other"), password);

        mockMvc.perform(get("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        mockMvc.perform(get("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    @DisplayName("A draft project is not readable on the public project route")
    void draftIsNotPublic() throws Exception {
        String token = activeUser(unique("draft") + "@example.com", unique("draft"), "CorrectHorse9");
        String projectId = createProject(token, "Secret Draft");

        String slug = JsonPath.read(mockMvc.perform(get("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.data.slug");

        mockMvc.perform(get("/api/projects/" + slug))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A user token cannot reach the administrator API")
    void userCannotReachAdminApi() throws Exception {
        String token = activeUser(unique("notadmin") + "@example.com", unique("notadmin"), "CorrectHorse9");

        mockMvc.perform(get("/api/admin/projects")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("A user token cannot mint administrator access through the account API")
    void userCannotEscalateThroughRegistration() throws Exception {
        String email = unique("escalate") + "@example.com";
        String token = activeUser(email, unique("escalate"), "CorrectHorse9");

        mockMvc.perform(get("/api/v1/account/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles").value(org.hamcrest.Matchers.hasItem("ROLE_USER")))
                .andExpect(jsonPath("$.data.roles").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasItem("ROLE_SUPER_ADMIN"))));
    }

    @Test
    @DisplayName("Refreshing rotates the token, and replaying the old one kills every session")
    void refreshRotationRevokesTheFamily() throws Exception {
        String email = unique("rotate") + "@example.com";
        String password = "CorrectHorse9";
        verifyEmail(register(email, unique("rotate"), password));
        MvcResult first = loginRaw(email, password, 200);
        String oldRefresh = refreshToken(first);

        MvcResult second = mockMvc.perform(post("/api/v1/account/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + oldRefresh + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String newRefresh = refreshToken(second);
        assertNotEquals(oldRefresh, newRefresh);

        // Replaying the rotated token is treated as theft.
        mockMvc.perform(post("/api/v1/account/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + oldRefresh + "\"}"))
                .andExpect(status().isUnauthorized());

        // ...and the whole family is revoked, including the token issued a moment ago.
        mockMvc.perform(post("/api/v1/account/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + newRefresh + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("A published project never appears on the legacy public route")
    void publishedProjectStaysOffTheLegacyPublicRoute() throws Exception {
        String token = activeUser(unique("publish") + "@example.com", unique("publish"), "CorrectHorse9");

        String projectId = JsonPath.read(mockMvc.perform(post("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Wants publishing","shortSummary":"s","fullDescription":"d","status":"PUBLISHED"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        String slug = JsonPath.read(mockMvc.perform(get("/api/v1/me/projects/" + projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.data.slug");

        // The single-tenant public routes only serve legacy unowned content; a user project is
        // published through the portfolio page, never here.
        mockMvc.perform(get("/api/projects/" + slug)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Anonymous callers cannot touch the owner API")
    void anonymousCallersAreRejected() throws Exception {
        mockMvc.perform(get("/api/v1/me/projects")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/account/me")).andExpect(status().isUnauthorized());
    }
}
