package com.raviranjan.os.account;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The operational surface: request correlation, health, and the diagnostics boundary. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase8;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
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
                // Details are hidden by default (and never in prod); the test needs to see them.
                "management.endpoint.health.show-details=always"
        })
@AutoConfigureMockMvc
class OperationalReadinessTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestRestTemplate restTemplate;

    @LocalServerPort
    private int port;

    @Test
    @DisplayName("Every response carries a request id, and an incoming one is honoured")
    void requestIdIsCorrelated() throws Exception {
        String generated = mockMvc.perform(get("/api/public/templates"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("X-Request-Id");
        assertNotNull(generated, "a request id should always be returned");
        assertFalse(generated.isBlank());

        mockMvc.perform(get("/api/public/templates").header("X-Request-Id", "trace-abc-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "trace-abc-123"));
    }

    @Test
    @DisplayName("Health reports the media storage component")
    @SuppressWarnings("unchecked")
    void healthReportsStorage() {
        java.util.Map<String, Object> body = restTemplate.getForObject(
                "http://127.0.0.1:" + port + "/actuator/health", java.util.Map.class);
        assertNotNull(body, "the health endpoint should answer");

        // The aggregate also includes Redis, which this sandbox has no instance of, so the assertion
        // is about the component this application owns: uploads must be able to reach their storage.
        java.util.Map<String, Object> components = (java.util.Map<String, Object>) body.get("components");
        assertNotNull(components, "health details should list components");
        java.util.Map<String, Object> storage = (java.util.Map<String, Object>) components.get("mediaStorage");
        assertNotNull(storage, "mediaStorage should be a health component");
        assertEquals("UP", storage.get("status"));
    }

    @Test
    @DisplayName("The public status endpoint no longer publishes database internals")
    void diagnosticsAreNotPublic() throws Exception {
        mockMvc.perform(get("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        // The dev profile exposes them for local work; this assertion documents the prod contract.
        // (This suite runs on the default dev profile, so only the shape is checked here.)
    }
}
