package com.raviranjan.os.dto.portfolio;

import java.time.Instant;

public class PublicationStatusDto {

    private final String status;
    private final int version;
    private final Instant publishedAt;
    private final String publicPath;
    private final boolean hasUnpublishedChanges;

    public PublicationStatusDto(String status, int version, Instant publishedAt, String publicPath,
                                boolean hasUnpublishedChanges) {
        this.status = status;
        this.version = version;
        this.publishedAt = publishedAt;
        this.publicPath = publicPath;
        this.hasUnpublishedChanges = hasUnpublishedChanges;
    }

    public String getStatus() { return status; }
    public int getVersion() { return version; }
    public Instant getPublishedAt() { return publishedAt; }
    public String getPublicPath() { return publicPath; }
    public boolean isHasUnpublishedChanges() { return hasUnpublishedChanges; }
}
