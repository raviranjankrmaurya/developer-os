package com.raviranjan.os.domain.entity;

import com.raviranjan.os.common.BaseEntity;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/**
 * An immutable snapshot of a portfolio at the moment it was published.
 *
 * <p>The public route reads this, never the live tables, so editing a draft can never change what
 * a visitor sees until the owner publishes again.</p>
 */
@Entity
@Table(name = "portfolio_publications",
        uniqueConstraints = @UniqueConstraint(name = "ux_publication_version",
                columnNames = {"portfolio_id", "version"}))
public class PortfolioPublication extends BaseEntity {

    @Column(name = "portfolio_id", nullable = false)
    private UUID portfolioId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "snapshot", nullable = false, columnDefinition = "TEXT")
    private String snapshot;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    public UUID getPortfolioId() { return portfolioId; }
    public void setPortfolioId(UUID portfolioId) { this.portfolioId = portfolioId; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public String getSnapshot() { return snapshot; }
    public void setSnapshot(String snapshot) { this.snapshot = snapshot; }

    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
}
