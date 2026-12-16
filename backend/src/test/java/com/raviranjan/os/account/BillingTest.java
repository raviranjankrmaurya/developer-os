package com.raviranjan.os.account;

import com.jayway.jsonpath.JsonPath;
import com.raviranjan.os.domain.entity.PortfolioTemplate;
import com.raviranjan.os.repository.PortfolioTemplateRepository;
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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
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
 * Billing: checkout, webhook verification, idempotency, and the entitlement rules that decide
 * template access.
 */
@SpringBootTest(properties = {
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase6;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
        "app.billing.webhook-secret=test-webhook-secret"
})
@AutoConfigureMockMvc
class BillingTest {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_-]+)");
    private static final String PASSWORD = "CorrectHorse9";
    private static final String WEBHOOK_SECRET = "test-webhook-secret";
    private static final int PAID_PRICE = 199900;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PortfolioTemplateRepository templateRepository;

    @MockBean
    private EmailSender emailSender;

    /** The editorial template is made paid for this suite so the entitlement path is exercised. */
    @BeforeEach
    void makeEditorialPaid() {
        PortfolioTemplate editorial = templateRepository.findBySlug("editorial").orElseThrow();
        if (editorial.getPriceCents() != PAID_PRICE) {
            editorial.setPriceCents(PAID_PRICE);
            templateRepository.save(editorial);
        }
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

    private String sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    private void deliverWebhook(String type, String providerRef) throws Exception {
        String payload = """
                {"eventId":"evt_%s","providerRef":"%s","type":"%s","status":"ok"}
                """.formatted(UUID.randomUUID(), providerRef, type);
        mockMvc.perform(post("/api/public/billing/webhook/sandbox")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .header("X-Signature", sign(payload)))
                .andExpect(status().isOk());
    }

    private String buyTemplate(String token, String slug) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/me/billing/templates/" + slug + "/checkout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.providerRef");
    }

    private String subscribe(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/me/billing/subscription/checkout")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"planCode\":\"pro\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.providerRef");
    }

    private void selectTemplate(String token, String slug, int expectedStatus) throws Exception {
        mockMvc.perform(put("/api/v1/me/template")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"" + slug + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("Plans are public and the free template needs no payment")
    void plansAndFreeTemplate() throws Exception {
        mockMvc.perform(get("/api/public/billing/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("pro"));

        String token = activeUser();
        selectTemplate(token, "reference", 200);
    }

    @Test
    @DisplayName("A paid template is refused until it is paid for, then granted")
    void purchaseGrantsPermanentAccess() throws Exception {
        String token = activeUser();

        selectTemplate(token, "editorial", 402);

        String providerRef = buyTemplate(token, "editorial");
        deliverWebhook("payment.captured", providerRef);

        selectTemplate(token, "editorial", 200);

        mockMvc.perform(get("/api/v1/me/billing").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.purchases.length()").value(1))
                .andExpect(jsonPath("$.data.entitlements[0].source").value("PURCHASE"))
                .andExpect(jsonPath("$.data.entitlements[0].active").value(true))
                .andExpect(jsonPath("$.data.entitlements[0].expiresAt").doesNotExist());
    }

    @Test
    @DisplayName("A repeated webhook does not grant a second purchase")
    void webhookIsIdempotent() throws Exception {
        String token = activeUser();
        String providerRef = buyTemplate(token, "editorial");

        deliverWebhook("payment.captured", providerRef);
        deliverWebhook("payment.captured", providerRef);

        mockMvc.perform(get("/api/v1/me/billing").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.purchases.length()").value(1));
    }

    @Test
    @DisplayName("A webhook with a bad signature is rejected and changes nothing")
    void badSignatureIsRejected() throws Exception {
        String token = activeUser();
        String providerRef = buyTemplate(token, "editorial");

        String payload = """
                {"eventId":"evt_x","providerRef":"%s","type":"payment.captured","status":"ok"}
                """.formatted(providerRef);
        mockMvc.perform(post("/api/public/billing/webhook/sandbox")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .header("X-Signature", "deadbeef"))
                .andExpect(status().isBadRequest());

        // Still locked.
        selectTemplate(token, "editorial", 402);
    }

    @Test
    @DisplayName("A subscription grants access while it lasts and loses it when it ends")
    void subscriptionExpiryRevokesAccess() throws Exception {
        String token = activeUser();
        String providerRef = subscribe(token);
        deliverWebhook("payment.captured", providerRef);

        selectTemplate(token, "editorial", 200);

        deliverWebhook("subscription.expired", providerRef);

        selectTemplate(token, "editorial", 402);

        mockMvc.perform(get("/api/v1/me/billing").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.data.subscription.status").value("EXPIRED"));
    }

    @Test
    @DisplayName("A purchase outlives a subscription")
    void purchaseSurvivesSubscriptionExpiry() throws Exception {
        String token = activeUser();

        String purchaseRef = buyTemplate(token, "editorial");
        deliverWebhook("payment.captured", purchaseRef);

        String subscriptionRef = subscribe(token);
        deliverWebhook("payment.captured", subscriptionRef);
        deliverWebhook("subscription.expired", subscriptionRef);

        // The permanent entitlement from the purchase is untouched.
        selectTemplate(token, "editorial", 200);
    }

    @Test
    @DisplayName("Buying a free template is refused, and so is a second purchase")
    void purchaseGuards() throws Exception {
        String token = activeUser();
        mockMvc.perform(post("/api/v1/me/billing/templates/reference/checkout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        String providerRef = buyTemplate(token, "editorial");
        deliverWebhook("payment.captured", providerRef);

        mockMvc.perform(post("/api/v1/me/billing/templates/editorial/checkout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("One user's purchase does not unlock another user's template")
    void entitlementsArePerUser() throws Exception {
        String buyer = activeUser();
        String providerRef = buyTemplate(buyer, "editorial");
        deliverWebhook("payment.captured", providerRef);
        selectTemplate(buyer, "editorial", 200);

        String other = activeUser();
        selectTemplate(other, "editorial", 402);
    }
}
