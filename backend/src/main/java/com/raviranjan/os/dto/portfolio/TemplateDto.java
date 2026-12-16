package com.raviranjan.os.dto.portfolio;

import com.raviranjan.os.domain.entity.PortfolioTemplate;

public class TemplateDto {

    private final String slug;
    private final String name;
    private final String description;
    private final String category;
    private final int priceCents;
    private final int version;

    public TemplateDto(PortfolioTemplate template) {
        this.slug = template.getSlug();
        this.name = template.getName();
        this.description = template.getDescription();
        this.category = template.getCategory();
        this.priceCents = template.getPriceCents();
        this.version = template.getCurrentVersion();
    }

    public String getSlug() { return slug; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public int getPriceCents() { return priceCents; }

    public boolean isPaid() { return priceCents > 0; }
    public int getVersion() { return version; }
}
