package com.raviranjan.os.service;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The allowlist of templates the application can actually render.
 *
 * <p>A row in the {@code templates} table describes a template; this registry decides whether the
 * running frontend has a component for it. Both must agree, so a template cannot be selected (or
 * published) unless the code to render it shipped with the application. Nothing here is loaded
 * from a database field or a user upload.</p>
 */
@Component
public class TemplateRegistry {

    /** Slug of the original portfolio design, and the default for every new account. */
    public static final String DEFAULT_SLUG = "reference";

    private static final List<String> SUPPORTED = List.of(DEFAULT_SLUG, "editorial");

    public boolean isSupported(String slug) {
        return slug != null && SUPPORTED.contains(slug);
    }

    public List<String> supported() {
        return SUPPORTED;
    }

    /** Falls back to the reference template rather than rendering nothing. */
    public String resolveOrDefault(String slug) {
        return isSupported(slug) ? slug : DEFAULT_SLUG;
    }
}
