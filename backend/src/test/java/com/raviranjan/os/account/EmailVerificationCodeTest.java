package com.raviranjan.os.account;

import com.jayway.jsonpath.JsonPath;
import com.raviranjan.os.service.EmailSender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Six-digit verification: the flow that works without a mail provider.
 *
 * <p>Expose-tokens is on for this suite, which is the setting that puts the code in the response
 * instead of only in an e-mail.</p>
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:verifycode;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
class EmailVerificationCodeTest {

    private static final String PASSWORD = "CorrectHorse9";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EmailSender emailSender;

    private String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String register() throws Exception {
        String email = unique("code") + "@example.com";
        mockMvc.perform(post("/api/v1/account/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","username":"%s","password":"%s"}
                                """.formatted(email, unique("code"), PASSWORD)))
                .andExpect(status().isCreated());
        return email;
    }

    private String requestCode(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/account/resend-verification")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String code = JsonPath.read(result.getResponse().getContentAsString(), "$.data.code");
        assertNotNull(code, "the code should be returned while expose-tokens is on");
        assertEquals(6, code.length());
        return code;
    }

    private void verifyWithCode(String email, String code, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/v1/account/verify-email-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    private int login(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/account/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getResponse().getStatus();
    }

    @Test
    @DisplayName("A code from the response verifies the account, and then sign-in works")
    void codeVerifiesTheAccount() throws Exception {
        String email = register();
        assertEquals(401, login(email), "an unverified account must not sign in");

        String code = requestCode(email);
        verifyWithCode(email, code, 200);

        assertEquals(200, login(email), "a verified account signs in");
    }

    @Test
    @DisplayName("A wrong code is refused and the account stays unverified")
    void wrongCodeIsRefused() throws Exception {
        String email = register();
        String code = requestCode(email);
        String wrong = code.equals("000000") ? "111111" : "000000";

        verifyWithCode(email, wrong, 400);
        assertEquals(401, login(email));
    }

    @Test
    @DisplayName("Five wrong guesses burn the code, and the real one stops working")
    void repeatedGuessesBurnTheToken() throws Exception {
        String email = register();
        String code = requestCode(email);
        String wrong = code.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            verifyWithCode(email, wrong, 400);
        }

        verifyWithCode(email, code, 400);
        assertEquals(401, login(email));
    }

    @Test
    @DisplayName("A malformed code is rejected without touching the token")
    void malformedCodeIsRejected() throws Exception {
        String email = register();
        String code = requestCode(email);

        mockMvc.perform(post("/api/v1/account/verify-email-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"code\":\"12ab\"}"))
                .andExpect(status().isBadRequest());

        verifyWithCode(email, code, 200);
    }
}
