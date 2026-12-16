package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import com.raviranjan.os.domain.enums.TemplateStatus;
import jakarta.persistence.*;

/**
 * A presentation layer for portfolio content.
 *
 * <p>A template is a row of metadata plus a component that ships with the application. The slug is
 * the only thing a user can choose, and it is resolved against a fixed registry — a template can
 * never carry code supplied by a user or a template seller.</p>
 */
@Entity
@Table(name = "templates",
        uniqueConstraints = @UniqueConstraint(name = "ux_templates_slug", columnNames = "slug"))
public class PortfolioTemplate extends BaseEntity {

    @Column(nullable = false, length = 60)
    private String slug;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 60)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TemplateStatus status = TemplateStatus.DRAFT;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    /** Free templates are selectable by everyone; paid templates arrive with billing in Phase 6. */
    @Column(name = "price_cents", nullable = false)
    private int priceCents = 0;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public TemplateStatus getStatus() { return status; }
    public void setStatus(TemplateStatus status) { this.status = status; }

    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

    public int getPriceCents() { return priceCents; }
    public void setPriceCents(int priceCents) { this.priceCents = priceCents; }

    public int getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(int currentVersion) { this.currentVersion = currentVersion; }
}
