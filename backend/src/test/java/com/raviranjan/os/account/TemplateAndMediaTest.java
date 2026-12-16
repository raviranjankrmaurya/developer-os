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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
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

/** Template selection and the media library. */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase5;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
        "app.media.root=target/test-media"
})
@AutoConfigureMockMvc
class TemplateAndMediaTest {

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

    private String usernameOf(String token) throws Exception {
        MvcResult me = mockMvc.perform(get("/api/v1/account/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(me.getResponse().getContentAsString(), "$.data.username");
    }

    private byte[] pngBytes(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private String upload(String token, byte[] bytes, String name) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", name, "image/png", bytes);
        MvcResult result = mockMvc.perform(multipart("/api/v1/me/media")
                        .file(file)
                        .param("kind", "AVATAR")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.url");
    }

    // ------------------------------------------------------------------ templates

    @Test
    @DisplayName("Every account starts on the reference template")
    void defaultTemplate() throws Exception {
        String token = activeUser();
        mockMvc.perform(get("/api/v1/me/template").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("reference"));
    }

    @Test
    @DisplayName("The template list is public and includes both shipped templates")
    void templatesAreListed() throws Exception {
        String body = mockMvc.perform(get("/api/public/templates"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> slugs = JsonPath.read(body, "$.data[*].slug");
        assertTrue(slugs.contains("reference"));
        assertTrue(slugs.contains("editorial"));
    }

    @Test
    @DisplayName("An owner can switch template; an unknown slug is refused")
    void selectTemplate() throws Exception {
        String token = activeUser();

        mockMvc.perform(put("/api/v1/me/template")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"editorial\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("editorial"));

        mockMvc.perform(put("/api/v1/me/template")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"definitely-not-a-template\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("The published page keeps the template it was published with")
    void templateIsPartOfTheSnapshot() throws Exception {
        String token = activeUser();
        String username = usernameOf(token);

        mockMvc.perform(put("/api/v1/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Template Owner","headline":"Engineer","bio":"Text"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/me/portfolio/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/portfolios/" + username))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateSlug").value("reference"));

        // Switching afterwards changes nothing public until the owner publishes again.
        mockMvc.perform(put("/api/v1/me/template")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"editorial\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/portfolios/" + username))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateSlug").value("reference"));

        mockMvc.perform(post("/api/v1/me/portfolio/publish")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/public/portfolios/" + username))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.templateSlug").value("editorial"));
    }

    // ------------------------------------------------------------------ media

    @Test
    @DisplayName("An uploaded image is listed, readable publicly, and gone after deletion")
    void uploadAndServe() throws Exception {
        String token = activeUser();
        String url = upload(token, pngBytes(4, 3), "avatar.png");
        assertTrue(url.startsWith("/api/public/media/"));

        mockMvc.perform(get("/api/v1/me/media").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].width").value(4))
                .andExpect(jsonPath("$.data[0].height").value(3))
                .andExpect(jsonPath("$.data[0].mimeType").value("image/png"));

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));

        String id = url.substring(url.lastIndexOf('/') + 1);
        mockMvc.perform(delete("/api/v1/me/media/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Non-images are refused even when the declared type says image")
    void rejectsNonImages() throws Exception {
        String token = activeUser();
        MockMultipartFile file = new MockMultipartFile("file", "not-an-image.png", "image/png",
                "this is plain text, not an image".getBytes());
        mockMvc.perform(multipart("/api/v1/me/media")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Oversized uploads are refused")
    void rejectsOversize() throws Exception {
        String token = activeUser();
        byte[] big = new byte[6 * 1024 * 1024];
        big[0] = (byte) 0x89;
        big[1] = 0x50;
        big[2] = 0x4E;
        big[3] = 0x47;
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", big);
        mockMvc.perform(multipart("/api/v1/me/media")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A user cannot delete another user's upload")
    void deleteIsOwnerScoped() throws Exception {
        String tokenA = activeUser();
        String url = upload(tokenA, pngBytes(2, 2), "a.png");
        String id = url.substring(url.lastIndexOf('/') + 1);

        String tokenB = activeUser();
        mockMvc.perform(delete("/api/v1/me/media/" + id).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Still there for its owner.
        mockMvc.perform(get("/api/v1/me/media").header("Authorization", "Bearer " + tokenA))
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    @DisplayName("Uploading requires authentication")
    void uploadRequiresAuth() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", pngBytes(1, 1));
        mockMvc.perform(multipart("/api/v1/me/media").file(file)).andExpect(status().isUnauthorized());
    }
}
