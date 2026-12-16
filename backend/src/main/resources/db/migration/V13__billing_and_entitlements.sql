-- ============================================================================
-- V13 — Billing and entitlements
--
-- The rule this schema encodes: a one-time purchase grants permanent access
-- (entitlements.expires_at IS NULL), a subscription grants access until its
-- period end. Expiry revokes access and never touches the user's content.
--
-- A transaction is only fulfilled by a verified webhook, and provider_ref is
-- unique, which is what makes a repeated delivery harmless.
-- ============================================================================

CREATE TABLE IF NOT EXISTS subscription_plans (
    id          UUID PRIMARY KEY,
    code        VARCHAR(60) NOT NULL,
    name        VARCHAR(120) NOT NULL,
    description TEXT,
    price_cents INTEGER NOT NULL,
    billing_interval VARCHAR(20) NOT NULL DEFAULT 'MONTH',
    period_days INTEGER NOT NULL DEFAULT 30,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_plans_code ON subscription_plans (code);

CREATE TABLE IF NOT EXISTS subscriptions (
    id                 UUID PRIMARY KEY,
    user_id            UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    plan_id            UUID NOT NULL REFERENCES subscription_plans (id),
    status             VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    provider           VARCHAR(40) NOT NULL,
    provider_ref       VARCHAR(120),
    current_period_end TIMESTAMP WITH TIME ZONE NOT NULL,
    cancelled_at       TIMESTAMP WITH TIME ZONE,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_subs_user ON subscriptions (user_id);

CREATE TABLE IF NOT EXISTS transactions (
    id            UUID PRIMARY KEY,
    user_id       UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind          VARCHAR(30) NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    provider      VARCHAR(40) NOT NULL,
    provider_ref  VARCHAR(120) NOT NULL,
    amount_cents  INTEGER NOT NULL,
    currency      VARCHAR(3) NOT NULL DEFAULT 'INR',
    template_slug VARCHAR(60),
    plan_code     VARCHAR(60),
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_tx_provider_ref ON transactions (provider_ref);
CREATE INDEX        IF NOT EXISTS ix_tx_user         ON transactions (user_id);

CREATE TABLE IF NOT EXISTS template_purchases (
    id             UUID PRIMARY KEY,
    user_id        UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    template_id    UUID NOT NULL REFERENCES templates (id),
    transaction_id UUID NOT NULL REFERENCES transactions (id),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_purchase_user_template
    ON template_purchases (user_id, template_id);

CREATE TABLE IF NOT EXISTS entitlements (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    template_id UUID NOT NULL REFERENCES templates (id),
    source      VARCHAR(20) NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_ent_user          ON entitlements (user_id);
CREATE INDEX IF NOT EXISTS ix_ent_user_template ON entitlements (user_id, template_id);

INSERT INTO subscription_plans (id, code, name, description, price_cents, billing_interval, period_days, active, sort_order)
SELECT gen_random_uuid(), 'pro', 'Pro',
       'Every paid template, for as long as the subscription is active.', 29900, 'MONTH', 30, TRUE, 0
WHERE NOT EXISTS (SELECT 1 FROM subscription_plans WHERE code = 'pro');
