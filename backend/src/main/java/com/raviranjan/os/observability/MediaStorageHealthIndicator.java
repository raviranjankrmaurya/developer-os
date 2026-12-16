package com.raviranjan.os.observability;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Readiness for uploads: the media directory must exist and be writable.
 *
 * <p>A deploy that loses its storage looks perfectly healthy on a database ping and then fails every
 * image upload, which is exactly the kind of failure a health check should catch first.</p>
 */
@Component
public class MediaStorageHealthIndicator implements HealthIndicator {

    private final Path root;

    public MediaStorageHealthIndicator(@Value("${app.media.root:./data/media}") String root) {
        this.root = Paths.get(root).toAbsolutePath().normalize();
    }

    @Override
    public Health health() {
        try {
            Files.createDirectories(root);
            if (!Files.isWritable(root)) {
                return Health.down().withDetail("mediaRoot", root.toString())
                        .withDetail("reason", "directory is not writable").build();
            }
            return Health.up().withDetail("mediaRoot", root.toString()).build();
        } catch (IOException e) {
            return Health.down().withDetail("mediaRoot", root.toString())
                    .withDetail("reason", e.getMessage()).build();
        }
    }
}
