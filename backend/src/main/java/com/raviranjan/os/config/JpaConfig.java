package com.raviranjan.os.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * JPA infrastructure, kept out of {@code RaviranjanOsApplication} on purpose.
 *
 * <p>Annotations on the application class are inherited by every {@code @WebMvcTest} slice, which
 * then tries to build JPA repositories and an auditing metamodel it has no database for — that is
 * why the controller slice tests could not start. As a plain {@code @Configuration} they are only
 * picked up by the full application context.</p>
 */
@Configuration
@EnableJpaRepositories(basePackages = "com.raviranjan.os.repository")
@EnableJpaAuditing
public class JpaConfig {
}
