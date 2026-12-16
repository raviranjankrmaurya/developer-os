package com.raviranjan.os.config;

import com.raviranjan.os.security.CustomUserDetailsService;
import com.raviranjan.os.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SecurityConfig.class);

    /** Comma-separated list of allowed browser origins, e.g. https://oneaios.vercel.app. Empty = no cross-origin. */
    @Value("${app.security.cors.allowed-origins:}")
    private String corsAllowedOrigins;

    /** Active Spring profiles, used to refuse insecure configuration in production. */
    @Value("${spring.profiles.active:}")
    private String activeProfiles;

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(CustomUserDetailsService userDetailsService, JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Response hardening. The API answers JSON, so the policy can be strict: nothing should
            // be loaded, framed or sniffed from an API response.
            .headers(headers -> headers
                    .contentTypeOptions(org.springframework.security.config.Customizer.withDefaults())
                    .frameOptions(frame -> frame.deny())
                    .referrerPolicy(referrer -> referrer.policy(
                            org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
                                    .ReferrerPolicy.NO_REFERRER))
                    .httpStrictTransportSecurity(hsts -> hsts
                            .includeSubDomains(true)
                            .maxAgeInSeconds(31_536_000))
                    .contentSecurityPolicy(csp -> csp.policyDirectives(
                            "default-src 'none'; frame-ancestors 'none'; base-uri 'none'"))
                    // Last in the chain: this one returns its own config type, not the headers one.
                    .permissionsPolicy(permissions -> permissions.policy(
                            "camera=(), microphone=(), geolocation=(), payment=()")))
            .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> {
                // Administrative actions that live under an otherwise public path prefix.
                auth.requestMatchers(HttpMethod.POST, "/api/activity/sync").hasAnyRole("SUPER_ADMIN", "ADMIN");

                // Session-bearing auth endpoints require a valid token.
                auth.requestMatchers("/api/v1/auth/me", "/api/v1/auth/change-password").authenticated();

                // Published portfolio content is public by definition.
                auth.requestMatchers("/api/public/**").permitAll();

                // Portfolio-owner identity: registration and recovery are public, the rest is not.
                auth.requestMatchers(
                        "/api/v1/account/register",
                        "/api/v1/account/verify-email",
                        "/api/v1/account/verify-email-code",
                        "/api/v1/account/resend-verification",
                        "/api/v1/account/login",
                        "/api/v1/account/refresh",
                        "/api/v1/account/forgot-password",
                        "/api/v1/account/reset-password"
                ).permitAll();
                auth.requestMatchers("/api/v1/account/**").authenticated();
                auth.requestMatchers("/api/v1/me/**").authenticated();

                // Public site assets and the public read-only API.
                auth.requestMatchers(
                    "/",
                    "/index.html",
                    "/admin",
                    "/admin_cms.html",
                    "/*.js",
                    "/*.css",
                    "/api",
                    "/error",
                    "/favicon.ico",
                    "/api/v1/auth/**",
                    "/api/projects/**",
                    "/api/skills/**",
                    "/api/articles/**",
                    "/api/research/**",
                    "/api/lab/**",
                    "/api/experiences/**",
                    "/api/education/**",
                    "/api/achievements/**",
                    "/api/certifications/**",
                    "/api/stories/**",
                    "/api/activity/**",
                    "/api/dsa/**",
                    "/api/profile/**",
                    "/api/contact/**",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/actuator/health",
                    "/api/settings/**",
                    "/api/analytics/**",
                    "/api/ai/**",
                    "/api/integrations/webhook/**"
                ).permitAll();
                // Admin API: a valid admin JWT is REQUIRED.
                auth.requestMatchers("/api/admin/**").hasAnyRole("SUPER_ADMIN", "ADMIN");
                // Deny by default: a new endpoint stays closed until it is listed above deliberately.
                auth.anyRequest().authenticated();
            });

        http.authenticationProvider(authenticationProvider());
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = java.util.Arrays.stream(corsAllowedOrigins.split(","))
                .map(String::trim).filter(o -> !o.isEmpty()).toList();
        boolean wildcard = origins.contains("*");
        if (wildcard && activeProfiles != null && activeProfiles.contains("prod")) {
            throw new IllegalStateException("SECURITY: app.security.cors.allowed-origins must list explicit origins "
                    + "in production. A wildcard origin is not allowed.");
        }
        if (wildcard) {
            log.warn("SECURITY: CORS is open to every origin. Set APP_CORS_ALLOWED_ORIGINS to your site's origin.");
        }
        // No configured origin means no browser cross-origin access at all.
        configuration.setAllowedOriginPatterns(origins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        // Auth uses a Bearer header, not cookies, so credentials are only needed for an explicit origin list.
        configuration.setAllowCredentials(!wildcard);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
