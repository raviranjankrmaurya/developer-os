-- ============================================================================
-- V14 — AI Studio
--
-- Two tables: the drafts the AI produces, and one row per request for quota and
-- cost. A draft is inert until the owner accepts it — nothing is ever written to
-- profile or project content by the model itself.
-- ============================================================================

CREATE TABLE IF NOT EXISTS ai_suggestions (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    feature     VARCHAR(40) NOT NULL,
    target_id   UUID,
    content     TEXT NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    model       VARCHAR(100),
    decided_at  TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_suggestions_user ON ai_suggestions (user_id, created_at);

CREATE TABLE IF NOT EXISTS ai_usage_events (
    id           UUID PRIMARY KEY,
    user_id      UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    feature      VARCHAR(40) NOT NULL,
    model        VARCHAR(100),
    input_chars  INTEGER NOT NULL DEFAULT 0,
    output_chars INTEGER NOT NULL DEFAULT 0,
    cost_micros  BIGINT NOT NULL DEFAULT 0,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_ai_usage_user ON ai_usage_events (user_id, created_at);
