package com.raviranjan.os.dto.portfolio;

import com.raviranjan.os.domain.entity.Project;

import java.util.UUID;

/** The project fields a public portfolio renders. Nothing internal, nothing private. */
public class PublishedProjectDto {

    private UUID id;
    private String slug;
    private String title;
    private String shortSummary;
    private String fullDescription;
    private String category;
    private boolean featured;
    private int displayOrder;
    private String liveDemoUrl;
    private String githubRepoUrl;
    private String featuredImageUrl;
    private String technologies;

    /** Required: the snapshot is serialised to JSON at publish time and read back verbatim. */
    public PublishedProjectDto() {
    }

    private PublishedProjectDto(Project project) {
        this.id = project.getId();
        this.slug = project.getSlug();
        this.title = project.getTitle();
        this.shortSummary = project.getShortSummary();
        this.fullDescription = project.getFullDescription();
        this.category = project.getCategory();
        this.featured = project.isFeatured();
        this.displayOrder = project.getDisplayOrder();
        this.liveDemoUrl = project.getLiveDemoUrl();
        this.githubRepoUrl = project.getGithubRepoUrl();
        this.featuredImageUrl = project.getFeaturedImageUrl();
        this.technologies = null;
    }

    public void setId(UUID id) { this.id = id; }
    public void setSlug(String slug) { this.slug = slug; }
    public void setTitle(String title) { this.title = title; }
    public void setShortSummary(String shortSummary) { this.shortSummary = shortSummary; }
    public void setFullDescription(String fullDescription) { this.fullDescription = fullDescription; }
    public void setCategory(String category) { this.category = category; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
    public void setLiveDemoUrl(String liveDemoUrl) { this.liveDemoUrl = liveDemoUrl; }
    public void setGithubRepoUrl(String githubRepoUrl) { this.githubRepoUrl = githubRepoUrl; }
    public void setFeaturedImageUrl(String featuredImageUrl) { this.featuredImageUrl = featuredImageUrl; }
    public void setTechnologies(String technologies) { this.technologies = technologies; }

    public static PublishedProjectDto from(Project project) {
        return new PublishedProjectDto(project);
    }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getShortSummary() { return shortSummary; }
    public String getFullDescription() { return fullDescription; }
    public String getCategory() { return category; }
    public boolean isFeatured() { return featured; }
    public int getDisplayOrder() { return displayOrder; }
    public String getLiveDemoUrl() { return liveDemoUrl; }
    public String getGithubRepoUrl() { return githubRepoUrl; }
    public String getFeaturedImageUrl() { return featuredImageUrl; }
    public String getTechnologies() { return technologies; }
}
