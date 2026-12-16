package com.raviranjan.os.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 1 security baseline, exercised through the real Spring Security filter chain:
 * anonymous access is denied by default, administrative actions stay closed, and the previously
 * hardcoded "Admin@123456" master password no longer authenticates anybody.
 */
@SpringBootTest(properties = {
        // DataSourceConfig reads this environment-style property first and connects through H2 here.
        "SPRING_DATASOURCE_URL=jdbc:h2:mem:phase1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "SPRING_DATASOURCE_USERNAME=sa",
        "SPRING_DATASOURCE_PASSWORD=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "spring.cache.type=simple",
        "app.seed.demo-content=false",
        "app.security.allow-default-jwt-secret=true",
        "app.bootstrap.admin.password="
})
@AutoConfigureMockMvc
class SecurityBaselineIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("A path that is not explicitly public is denied to anonymous callers")
    void unknownPathIsDenied() throws Exception {
        mockMvc.perform(get("/api/internal/not-listed")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Admin API rejects anonymous callers")
    void adminApiIsClosed() throws Exception {
        mockMvc.perform(get("/api/admin/projects")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("The activity sync trigger is an admin action, not a public one")
    void activitySyncIsClosed() throws Exception {
        mockMvc.perform(post("/api/activity/sync")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("The former hardcoded master password no longer authenticates an administrator")
    void masterPasswordIsGone() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"raviranjankr\",\"password\":\"Admin@123456\"}"))
                .andExpect(status().isUnauthorized());
    }
}
