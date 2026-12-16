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

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The four content types added to the dashboard: articles, research, lab, contribution stories. */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:contenttypes;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "SPRING_DATASOURCE_USERNAME=sa",
        "SPRING_DATASOURCE_PASSWORD=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "app.seed.demo-content=false",
        "app.security.allow-default-jwt-secret=true",
        "app.bootstrap.admin.password=",
        "app.media.root=target/test-media",
        "app.auth.expose-tokens-in-response=true"
})
@AutoConfigureMockMvc
class OwnedContentTypesTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String PASSWORD = "CorrectHorse9";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailSender emailSender;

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

    private String create(String token, String endpoint, String json) throws Exception {
        MvcResult result = mockMvc.perform(post(endpoint)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
    }

    @Test
    @DisplayName("An article is created, listed, and only its owner can change it")
    void articlesAreOwnerScoped() throws Exception {
        String owner = activeUser();
        String id = create(owner, "/api/v1/me/articles",
                "{\"title\":\"Scaling a Spring Boot API\",\"content\":\"Body text\"}");

        mockMvc.perform(get("/api/v1/me/articles").header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].slug").isNotEmpty());

        String other = activeUser();
        mockMvc.perform(get("/api/v1/me/articles").header("Authorization", "Bearer " + other))
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(put("/api/v1/me/articles/" + id)
                        .header("Authorization", "Bearer " + other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hijacked\",\"content\":\"x\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/v1/me/articles/" + id).header("Authorization", "Bearer " + other))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Research, lab experiments and contribution stories each create and list")
    void otherContentTypes() throws Exception {
        String owner = activeUser();

        create(owner, "/api/v1/me/research",
                "{\"title\":\"RAG on small corpora\",\"abstractText\":\"Abstract\",\"authors\":\"R. Kumar\"}");
        mockMvc.perform(get("/api/v1/me/research").header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.data.length()").value(1));

        create(owner, "/api/v1/me/lab",
                "{\"title\":\"Kafka replay\",\"objective\":\"Replay safely\",\"description\":\"Details\"}");
        mockMvc.perform(get("/api/v1/me/lab").header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.data.length()").value(1));

        create(owner, "/api/v1/me/stories",
                "{\"title\":\"Fixed a race in X\",\"repository\":\"org/repo\",\"problem\":\"Race\","
                        + "\"whatIContributed\":\"Patch\"}");
        mockMvc.perform(get("/api/v1/me/stories").header("Authorization", "Bearer " + owner))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    @DisplayName("Required fields are enforced on every new content type")
    void requiredFields() throws Exception {
        String owner = activeUser();

        mockMvc.perform(post("/api/v1/me/articles")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No body\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/me/research")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No abstract\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/me/lab")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No objective\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/me/stories")
                        .header("Authorization", "Bearer " + owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"No repository\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("The new endpoints are closed to anonymous callers")
    void requiresAuth() throws Exception {
        mockMvc.perform(get("/api/v1/me/articles")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/research")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/lab")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/me/stories")).andExpect(status().isUnauthorized());
    }
}
