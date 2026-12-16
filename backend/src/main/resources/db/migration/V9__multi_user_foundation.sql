-- ============================================================================
-- V9 — Multi-user foundation
--
-- Adds the portfolio-owner identity, its session and recovery tokens, and the
-- ownership column on user content. Existing rows are left with a NULL user_id
-- on purpose: the back-fill needs to know which account owns the current
-- single-tenant content, so it is a deliberate, separate step:
--
--   -- 1. create the owner account through POST /api/v1/account/register
--   -- 2. attach the existing content to it
--   UPDATE projects       SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE experiences    SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE education      SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE skills         SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE achievements   SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE certifications SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE articles       SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE research       SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE lab_experiments SET user_id = :owner_id WHERE user_id IS NULL;
--   UPDATE profiles       SET user_id = :owner_id WHERE user_id IS NULL;
--   -- 3. only then, in a later migration, make the columns NOT NULL
--
-- Until step 3 the application enforces ownership on every read and write;
-- the NULL rows are the legacy single-tenant content and stay public.
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id                    UUID PRIMARY KEY,
    email                 VARCHAR(255) NOT NULL,
    username              VARCHAR(60)  NOT NULL,
    password_hash         VARCHAR(255) NOT NULL,
    display_name          VARCHAR(150),
    status                VARCHAR(32)  NOT NULL DEFAULT 'PENDING_VERIFICATION',
    email_verified_at     TIMESTAMP WITH TIME ZONE,
    last_login_at         TIMESTAMP WITH TIME ZONE,
    failed_login_attempts INTEGER      NOT NULL DEFAULT 0,
    locked_until          TIMESTAMP WITH TIME ZONE,
    created_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    deleted_at            TIMESTAMP WITH TIME ZONE
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_email    ON users (LOWER(email));
CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username ON users (LOWER(username));
CREATE INDEX        IF NOT EXISTS ix_users_status   ON users (status);

CREATE TABLE IF NOT EXISTS user_account_roles (
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id UUID NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id               UUID PRIMARY KEY,
    user_id          UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash       VARCHAR(64) NOT NULL,
    expires_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at       TIMESTAMP WITH TIME ZONE,
    replaced_by_hash VARCHAR(64),
    user_agent       VARCHAR(300),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_rt_token_hash ON refresh_tokens (token_hash);
CREATE INDEX        IF NOT EXISTS ix_rt_user       ON refresh_tokens (user_id);

CREATE TABLE IF NOT EXISTS email_verification_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at    TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_evt_token_hash ON email_verification_tokens (token_hash);

CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id         UUID PRIMARY KEY,
    user_id    UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used_at    TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS ux_prt_token_hash ON password_reset_tokens (token_hash);

-- The portfolio-owner role. Administrators keep their existing roles.
INSERT INTO roles (id, name, description)
SELECT gen_random_uuid(), 'ROLE_USER', 'Portfolio owner: manages their own portfolio only'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE name = 'ROLE_USER');

-- Ownership columns. Nullable here; NOT NULL lands in a later migration after the back-fill.
ALTER TABLE projects        ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE experiences     ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE education       ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE skills          ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE achievements    ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE certifications  ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE articles        ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE research        ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE lab_experiments ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE profiles        ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);

CREATE INDEX IF NOT EXISTS ix_projects_user        ON projects (user_id);
CREATE INDEX IF NOT EXISTS ix_experiences_user     ON experiences (user_id);
CREATE INDEX IF NOT EXISTS ix_education_user       ON education (user_id);
CREATE INDEX IF NOT EXISTS ix_skills_user          ON skills (user_id);
CREATE INDEX IF NOT EXISTS ix_achievements_user    ON achievements (user_id);
CREATE INDEX IF NOT EXISTS ix_certifications_user  ON certifications (user_id);
CREATE INDEX IF NOT EXISTS ix_articles_user        ON articles (user_id);
CREATE INDEX IF NOT EXISTS ix_research_user        ON research (user_id);
CREATE INDEX IF NOT EXISTS ix_lab_experiments_user ON lab_experiments (user_id);
CREATE INDEX IF NOT EXISTS ix_profiles_user        ON profiles (user_id);
