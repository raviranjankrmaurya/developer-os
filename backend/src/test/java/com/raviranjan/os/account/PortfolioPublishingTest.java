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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * The public portfolio engine: publishing, the snapshot contract, preview access and the sitemap.
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase4;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
class PortfolioPublishingTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String PASSWORD = "CorrectHorse9";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailSender emailSender;

    // ------------------------------------------------------------------ helpers

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private record Owner(String username, String token) {}

    private Owner activeOwner() throws Exception {
        String email = unique("owner") + "@example.com";
        String username = unique("owner");
        mockMvc.perform(post("/api/v1/account/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s","displayName":"Portfolio Owner"}
                                """.formatted(email, username, PASSWORD)))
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
        assertNotNull(verification);

        mockMvc.perform(post("/api/v1/account/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verification + "\"}"))
                .andExpect(status().isOk());

        MvcResult login = mockMvc.perform(post("/api/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return new Owner(username, JsonPath.read(login.getResponse().getContentAsString(), "$.data.accessToken"));
    }

    private void writeProfile(String token, String fullName) throws Exception {
        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"%s","headline":"Backend engineer","bio":"Builds things.","location":"Bengaluru"}
                                """.formatted(fullName)))
                .andExpect(status().isOk());
    }

    private void addProject(String token, String title, String status) throws Exception {
        mockMvc.perform(post("/api/v1/me/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","shortSummary":"Summary","fullDescription":"Detail","status":"%s"}
                                """.formatted(title, status)))
                .andExpect(status().isCreated());
    }

    private void publish(String token) throws Exception {
        mockMvc.perform(post("/api/v1/me/portfolio/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").exists());
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("Publishing exposes the portfolio publicly; unpublishing takes it down")
    void publishAndUnpublish() throws Exception {
        Owner owner = activeOwner();
        writeProfile(owner.token(), "Published Owner");
        addProject(owner.token(), "Live project", "PUBLISHED");

        // Nothing is public before the first publish.
        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isNotFound());

        publish(owner.token());

        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Published Owner"))
                .andExpect(jsonPath("$.data.projects.length()").value(1))
                .andExpect(jsonPath("$.data.projects[0].title").value("Live project"));

        mockMvc.perform(post("/api/v1/me/portfolio/unpublish")
                        .header("Authorization", "Bearer " + owner.token()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Draft projects never reach the public snapshot")
    void draftsAreNotPublished() throws Exception {
        Owner owner = activeOwner();
        writeProfile(owner.token(), "Draft Owner");
        addProject(owner.token(), "Shipped", "PUBLISHED");
        addProject(owner.token(), "Work in progress", "DRAFT");

        publish(owner.token());

        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projects.length()").value(1))
                .andExpect(jsonPath("$.data.projects[0].title").value("Shipped"));
    }

    @Test
    @DisplayName("Editing after publishing changes nothing public until the owner publishes again")
    void publishedSnapshotIsImmutable() throws Exception {
        Owner owner = activeOwner();
        writeProfile(owner.token(), "Version One");
        publish(owner.token());

        writeProfile(owner.token(), "Version Two");

        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Version One"));

        // The status endpoint reports that the draft has moved on.
        mockMvc.perform(get("/api/v1/me/portfolio/status")
                        .header("Authorization", "Bearer " + owner.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.hasUnpublishedChanges").value(true));

        publish(owner.token());

        mockMvc.perform(get("/api/public/portfolios/" + owner.username()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Version Two"))
                .andExpect(jsonPath("$.data.version").value(2));
    }

    @Test
    @DisplayName("One owner's portfolio is not public until that owner publishes it")
    void otherOwnersStayPrivate() throws Exception {
        Owner published = activeOwner();
        writeProfile(published.token(), "Public Owner");
        publish(published.token());

        Owner unpublished = activeOwner();
        writeProfile(unpublished.token(), "Private Owner");

        mockMvc.perform(get("/api/public/portfolios/" + published.username()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/portfolios/" + unpublished.username()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A preview token shows the owner their own draft and nobody else's")
    void previewIsOwnerOnly() throws Exception {
        Owner owner = activeOwner();
        writeProfile(owner.token(), "Preview Owner");
        addProject(owner.token(), "Ready to publish", "PUBLISHED");
        addProject(owner.token(), "Hidden project draft", "DRAFT");

        MvcResult tokenResult = mockMvc.perform(get("/api/v1/me/portfolio/preview-token")
                        .header("Authorization", "Bearer " + owner.token()))
                .andExpect(status().isOk())
                .andReturn();
        String previewToken = JsonPath.read(tokenResult.getResponse().getContentAsString(), "$.data.token");

        // The draft, including its unpublished project, is visible to its owner.
        mockMvc.perform(get("/api/public/portfolios/" + owner.username + "/preview")
                        .param("token", previewToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.projects.length()").value(1))
                .andExpect(jsonPath("$.data.projects[0].title").value("Ready to publish"))
                .andExpect(header().string("X-Robots-Tag", "noindex, nofollow"));

        // ...but the same token cannot open somebody else's portfolio.
        Owner other = activeOwner();
        mockMvc.perform(get("/api/public/portfolios/" + other.username() + "/preview")
                        .param("token", previewToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/public/portfolios/" + owner.username + "/preview")
                        .param("token", "not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("The sitemap lists published portfolios only")
    void sitemapListsPublishedOnly() throws Exception {
        Owner published = activeOwner();
        writeProfile(published.token(), "Sitemap Owner");
        publish(published.token());

        Owner unpublished = activeOwner();
        writeProfile(unpublished.token(), "Not In Sitemap");

        String body = mockMvc.perform(get("/api/public/portfolios/sitemap"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<String> usernames = JsonPath.read(body, "$.data.usernames");
        assertTrue(usernames.contains(published.username()));
        assertFalse(usernames.contains(unpublished.username()));
    }

    @Test
    @DisplayName("Publishing requires authentication")
    void publishingRequiresAuth() throws Exception {
        mockMvc.perform(post("/api/v1/me/portfolio/publish")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/portfolio/status")).andExpect(status().isUnauthorized());
    }
}
