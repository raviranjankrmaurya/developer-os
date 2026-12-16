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
 * Ownership across the whole portfolio editor surface: profile, social links, experience,
 * education, skills, achievements and certifications.
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase3;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
class OwnedPortfolioIsolationTest {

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

    private String verificationToken(String email) {
        ArgumentCaptor<String> to = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(emailSender, atLeastOnce()).send(to.capture(), anyString(), body.capture());
        List<String> recipients = to.getAllValues();
        List<String> bodies = body.getAllValues();
        for (int i = recipients.size() - 1; i >= 0; i--) {
            if (email.equalsIgnoreCase(recipients.get(i))) {
                Matcher m = TOKEN.matcher(bodies.get(i));
                assertTrue(m.find());
                return m.group(1);
            }
        }
        throw new AssertionError("no verification email for " + email);
    }

    private String activeUser() throws Exception {
        String email = unique("owner") + "@example.com";
        mockMvc.perform(post("/api/v1/account/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s"}
                                """.formatted(email, unique("owner"), PASSWORD)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/account/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verificationToken(email) + "\"}"))
                .andExpect(status().isOk());
        MvcResult login = mockMvc.perform(post("/api/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(login.getResponse().getContentAsString(), "$.data.accessToken");
    }

    private String createExperience(String token, String company) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/me/experiences")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"company":"%s","role":"Engineer","startDate":"2024-01-01","current":true}
                                """.formatted(company)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("A cannot read, edit or delete B's experience entry")
    void experienceIsOwnerScoped() throws Exception {
        String tokenA = activeUser();
        String id = createExperience(tokenA, "Acme A");

        String tokenB = activeUser();

        mockMvc.perform(put("/api/v1/me/experiences/" + id)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"company":"Hijack","role":"x","startDate":"2024-01-01"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/me/experiences/" + id)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/me/experiences")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].company").value("Acme A"));

        mockMvc.perform(get("/api/v1/me/experiences")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    @DisplayName("Each owner has their own profile row, created on first access")
    void profileIsPerOwner() throws Exception {
        String tokenA = activeUser();
        String tokenB = activeUser();

        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alice A","headline":"Backend engineer","bio":"Alice bio"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Alice A"));

        // B's profile is untouched by A's edit and is not A's row.
        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value(org.hamcrest.Matchers.not("Alice A")));
    }

    @Test
    @DisplayName("Profile update rejects a missing headline instead of storing half a profile")
    void profileValidation() throws Exception {
        String token = activeUser();
        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Only A Name\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Social links are replaced per owner")
    void socialLinksAreOwnerScoped() throws Exception {
        String tokenA = activeUser();
        String tokenB = activeUser();

        mockMvc.perform(put("/api/v1/me/profile/social-links")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"platform":"GitHub","url":"https://github.com/alice","handle":"alice","visible":true}]
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].platform").value("GitHub"));

        mockMvc.perform(get("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.socialLinks.length()").value(0));
    }

    @Test
    @DisplayName("Two owners may both have a skill called Java; one owner may not have it twice")
    void skillNamesAreUniquePerOwner() throws Exception {
        String tokenA = activeUser();
        String tokenB = activeUser();

        mockMvc.perform(post("/api/v1/me/skills")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Java\",\"proficiency\":80}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/me/skills")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"java\",\"proficiency\":50}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/me/skills")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Java\",\"proficiency\":60}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Education, achievements and certifications are owner-scoped")
    void remainingContentIsOwnerScoped() throws Exception {
        String tokenA = activeUser();
        String tokenB = activeUser();

        String educationId = JsonPath.read(mockMvc.perform(post("/api/v1/me/education")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"institution":"A Institute","degree":"BCA","field":"CS","startDate":"2022-07-01"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        String achievementId = JsonPath.read(mockMvc.perform(post("/api/v1/me/achievements")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"A award","organization":"A org","date":"2024-02-02"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        String certificationId = JsonPath.read(mockMvc.perform(post("/api/v1/me/certifications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"A cert","issuer":"A issuer","issueDate":"2024-03-03"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.data.id");

        for (String path : List.of("/api/v1/me/education/", "/api/v1/me/achievements/",
                "/api/v1/me/certifications/")) {
            String id = path.contains("education") ? educationId
                    : path.contains("achievements") ? achievementId : certificationId;
            mockMvc.perform(delete(path + id).header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isNotFound());
        }

        mockMvc.perform(get("/api/v1/me/education").header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/v1/me/education").header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/v1/me/achievements").header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.data.length()").value(0));
        mockMvc.perform(get("/api/v1/me/certifications").header("Authorization", "Bearer " + tokenB))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    @DisplayName("The portfolio editor is closed to anonymous callers")
    void anonymousIsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/me/profile")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/experiences")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/me/skills")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Java\"}"))
                .andExpect(status().isUnauthorized());
    }
}
