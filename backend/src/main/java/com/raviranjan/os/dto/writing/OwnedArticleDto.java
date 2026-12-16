package com.raviranjan.os.dto.writing;

import com.raviranjan.os.domain.entity.Article;

import java.util.UUID;

/** An article as the owner edits it: identity plus the fields the dashboard writes. */
public class OwnedArticleDto {

    private UUID id;
    private String slug;
    private String title;
    private String summary;
    private String content;
    private String coverImageUrl;
    private String status;
    private String seoTitle;
    private String seoDescription;
    private int readingTimeMinutes = 5;

    public static OwnedArticleDto from(Article article) {
        OwnedArticleDto dto = new OwnedArticleDto();
        dto.id = article.getId();
        dto.slug = article.getSlug();
        dto.title = article.getTitle();
        dto.summary = article.getSummary();
        dto.content = article.getContent();
        dto.coverImageUrl = article.getCoverImageUrl();
        dto.status = article.getStatus() == null ? null : article.getStatus().name();
        dto.seoTitle = article.getSeoTitle();
        dto.seoDescription = article.getSeoDescription();
        dto.readingTimeMinutes = article.getReadingTimeMinutes();
        return dto;
    }

    public UUID getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSeoTitle() { return seoTitle; }
    public void setSeoTitle(String seoTitle) { this.seoTitle = seoTitle; }
    public String getSeoDescription() { return seoDescription; }
    public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }
    public int getReadingTimeMinutes() { return readingTimeMinutes; }
    public void setReadingTimeMinutes(int readingTimeMinutes) { this.readingTimeMinutes = readingTimeMinutes; }
}
