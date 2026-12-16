package com.raviranjan.os.service;

import com.raviranjan.os.dto.portfolio.PortfolioSnapshotDto;
import com.raviranjan.os.dto.portfolio.PublicationStatusDto;

import java.util.List;
import java.util.UUID;

/** Draft preview, publish/unpublish and the public read path for portfolios. */
public interface PortfolioPublishingService {

    PublicationStatusDto status(UUID ownerId);

    PortfolioSnapshotDto publish(UUID ownerId);

    void unpublish(UUID ownerId);

    /** What the owner would publish right now, without publishing it. */
    PortfolioSnapshotDto draftSnapshot(UUID ownerId);

    /** A short-lived token that lets the owner open their own draft on the public URL. */
    String createPreviewToken(UUID ownerId);

    /** The published snapshot for a username, or a 404 when it is not published. */
    PortfolioSnapshotDto publishedSnapshot(String username);

    /** The draft snapshot for a username, only with a preview token belonging to that owner. */
    PortfolioSnapshotDto previewSnapshot(String username, String previewToken);

    /** Published usernames, for the sitemap. */
    List<String> publishedUsernames();
}
