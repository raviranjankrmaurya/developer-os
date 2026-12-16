-- ============================================================================
-- V11 — Public portfolio engine
--
-- A portfolio has one publication state and an append-only list of snapshots.
-- The public route reads the latest snapshot, never the live content tables, so
-- editing a draft cannot change what a visitor sees until the owner publishes.
-- ============================================================================

CREATE TABLE IF NOT EXISTS portfolios (
    id              UUID PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    current_version INTEGER NOT NULL DEFAULT 0,
    published_at    TIMESTAMP WITH TIME ZONE,
    unpublished_at  TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_portfolios_user   ON portfolios (user_id);
CREATE INDEX        IF NOT EXISTS ix_portfolios_status ON portfolios (status);

CREATE TABLE IF NOT EXISTS portfolio_publications (
    id           UUID PRIMARY KEY,
    portfolio_id UUID NOT NULL REFERENCES portfolios (id) ON DELETE CASCADE,
    user_id      UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    version      INTEGER NOT NULL,
    snapshot     TEXT NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_publication_version
    ON portfolio_publications (portfolio_id, version);
CREATE INDEX IF NOT EXISTS ix_publication_user
    ON portfolio_publications (user_id);
