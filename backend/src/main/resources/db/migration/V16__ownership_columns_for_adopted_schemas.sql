-- ============================================================================
-- V16 — Ownership columns for databases that were adopted, not migrated
--
-- Why this exists: the production database was created by Hibernate
-- (ddl-auto=update) before ownership existed, then Flyway was introduced with
-- baseline-version=14 so that it would not replay V1 against tables that were
-- already there. That baseline also told Flyway that V9 — the migration that adds
-- user_id — had already run, which it never had. The result is a schema that
-- validates against everything except the columns V9 introduced:
--
--   Schema-validation: missing column [user_id] in table [articles]
--
-- Everything below is idempotent, so it is harmless on a database that already
-- has these columns (a fresh one, or one created by Hibernate since).
-- ============================================================================

ALTER TABLE projects            ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE experiences         ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE education           ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE skills              ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE achievements        ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE certifications      ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE articles            ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE research            ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE lab_experiments     ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);
ALTER TABLE profiles            ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);

-- V9 never covered contribution stories: the entity gained an owner in phase 8.
ALTER TABLE contribution_stories ADD COLUMN IF NOT EXISTS user_id UUID REFERENCES users (id);

-- Owner lookups are the hot path of every dashboard query.
CREATE INDEX IF NOT EXISTS ix_projects_owner            ON projects (user_id);
CREATE INDEX IF NOT EXISTS ix_experiences_owner         ON experiences (user_id);
CREATE INDEX IF NOT EXISTS ix_education_owner           ON education (user_id);
CREATE INDEX IF NOT EXISTS ix_skills_owner              ON skills (user_id);
CREATE INDEX IF NOT EXISTS ix_achievements_owner        ON achievements (user_id);
CREATE INDEX IF NOT EXISTS ix_certifications_owner      ON certifications (user_id);
CREATE INDEX IF NOT EXISTS ix_articles_owner            ON articles (user_id);
CREATE INDEX IF NOT EXISTS ix_research_owner            ON research (user_id);
CREATE INDEX IF NOT EXISTS ix_lab_owner                 ON lab_experiments (user_id);
CREATE INDEX IF NOT EXISTS ix_contribution_stories_owner ON contribution_stories (user_id);
