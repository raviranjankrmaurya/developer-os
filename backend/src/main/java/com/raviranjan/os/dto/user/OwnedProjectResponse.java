package com.raviranjan.os.dto.user;

import com.raviranjan.os.domain.entity.Project;

import java.time.Instant;
import java.util.UUID;

public class OwnedProjectResponse {

    private final UUID id;
    private final String slug;
    private final String title;
    private final String shortSummary;
    private final String fullDescription;
    private final String category;
    private final String status;
    private final boolean featured;
    private final int displayOrder;
    private final String liveDemoUrl;
    private final String githubRepoUrl;
    private final Instant createdAt;
    private final Instant updatedAt;

    private OwnedProjectResponse(Project p) {
        this.id = p.getId();
        this.slug = p.getSlug();
        this.title = p.getTitle();
        this.shortSummary = p.getShortSummary();
        this.fullDescription = p.getFullDescription();
        this.category = p.getCategory();
        this.status = p.getStatus() == null ? null : p.getStatus().name();
        this.featured = p.isFeatured();
        this.displayOrder = p.getDisplayOrder();
        this.liveDemoUrl = p.getLiveDemoUrl();
        this.githubRepoUrl = p.getGithubRepoUrl();
        this.createdAt = p.getCreatedAt();
        this.updatedAt = p.getUpdatedAt();
    }

    public static OwnedProjectResponse from(Project p) { return new OwnedProjectResponse(p); }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getShortSummary() { return shortSummary; }
    public String getFullDescription() { return fullDescription; }
    public String getCategory() { return category; }
    public String getStatus() { return status; }
    public boolean isFeatured() { return featured; }
    public int getDisplayOrder() { return displayOrder; }
    public String getLiveDemoUrl() { return liveDemoUrl; }
    public String getGithubRepoUrl() { return githubRepoUrl; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
