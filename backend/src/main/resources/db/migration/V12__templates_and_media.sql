-- ============================================================================
-- V12 — Template registry and media library
--
-- A template row is metadata only. Whether the running frontend can render it is
-- decided by TemplateRegistry in the application, so a row alone can never make
-- an unknown template selectable, and no template ever carries user-supplied
-- code.
-- ============================================================================

CREATE TABLE IF NOT EXISTS templates (
    id              UUID PRIMARY KEY,
    slug            VARCHAR(60) NOT NULL,
    name            VARCHAR(120) NOT NULL,
    description     TEXT,
    category        VARCHAR(60),
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    sort_order      INTEGER NOT NULL DEFAULT 0,
    price_cents     INTEGER NOT NULL DEFAULT 0,
    current_version INTEGER NOT NULL DEFAULT 1,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_templates_slug ON templates (slug);

CREATE TABLE IF NOT EXISTS user_template_preferences (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    template_id UUID NOT NULL REFERENCES templates (id),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_utp_user ON user_template_preferences (user_id);

CREATE TABLE IF NOT EXISTS media_assets (
    id            UUID PRIMARY KEY,
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind          VARCHAR(30) NOT NULL,
    storage_key   VARCHAR(300) NOT NULL,
    original_name VARCHAR(255),
    mime_type     VARCHAR(100) NOT NULL,
    bytes         BIGINT NOT NULL,
    width         INTEGER,
    height        INTEGER,
    deleted_at    TIMESTAMP WITH TIME ZONE,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_media_user        ON media_assets (user_id);
CREATE INDEX IF NOT EXISTS ix_media_storage_key ON media_assets (storage_key);

-- The two templates the application ships a component for.
INSERT INTO templates (id, slug, name, description, category, status, sort_order, price_cents, current_version)
SELECT gen_random_uuid(), 'reference', 'Reference',
       'The original Raviranjan.OS portfolio: dark ink canvas, one accent colour, dense technical typography.',
       'MINIMAL_DEVELOPER', 'PUBLISHED', 0, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM templates WHERE slug = 'reference');

INSERT INTO templates (id, slug, name, description, category, status, sort_order, price_cents, current_version)
SELECT gen_random_uuid(), 'editorial', 'Editorial',
       'A print-inspired layout: serif display type, ruled sections and a two-column reading rhythm.',
       'EDITORIAL_PORTFOLIO', 'PUBLISHED', 1, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM templates WHERE slug = 'editorial');
