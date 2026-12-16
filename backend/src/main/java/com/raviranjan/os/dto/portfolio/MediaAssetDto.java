package com.raviranjan.os.dto.portfolio;

import com.raviranjan.os.domain.entity.MediaAsset;

import java.time.Instant;
import java.util.UUID;

public class MediaAssetDto {

    private final UUID id;
    private final String kind;
    private final String url;
    private final String originalName;
    private final String mimeType;
    private final long bytes;
    private final Integer width;
    private final Integer height;
    private final Instant createdAt;

    public MediaAssetDto(MediaAsset asset) {
        this.id = asset.getId();
        this.kind = asset.getKind();
        // Opaque id: unguessable, and the same URL the portfolio renders.
        this.url = "/api/public/media/" + asset.getId();
        this.originalName = asset.getOriginalName();
        this.mimeType = asset.getMimeType();
        this.bytes = asset.getBytes();
        this.width = asset.getWidth();
        this.height = asset.getHeight();
        this.createdAt = asset.getCreatedAt();
    }

    public UUID getId() { return id; }
    public String getKind() { return kind; }
    public String getUrl() { return url; }
    public String getOriginalName() { return originalName; }
    public String getMimeType() { return mimeType; }
    public long getBytes() { return bytes; }
    public Integer getWidth() { return width; }
    public Integer getHeight() { return height; }
    public Instant getCreatedAt() { return createdAt; }
}
