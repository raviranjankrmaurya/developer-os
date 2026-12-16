package com.raviranjan.os.service;

import java.util.List;

/**
 * The templates this application ships: a slug plus the metadata the picker shows.
 *
 * <p>Kept in code rather than only in a migration so a deployment that runs with Flyway disabled
 * (the current Render setup uses Hibernate DDL) still has a populated catalogue. The rows are
 * inserted at startup if they are missing; V12 seeds the same data for Flyway-managed databases.</p>
 */
public final class TemplateCatalog {

    private TemplateCatalog() {
    }

    public record Entry(String slug, String name, String description, String category, int sortOrder) {
    }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("reference", "Reference",
                    "The original Raviranjan.OS portfolio: dark ink canvas, one accent colour, dense "
                            + "technical typography.",
                    "MINIMAL_DEVELOPER", 0),
            new Entry("editorial", "Editorial",
                    "A print-inspired layout: serif display type, ruled sections and a two-column "
                            + "reading rhythm.",
                    "EDITORIAL_PORTFOLIO", 1)
    );
}
