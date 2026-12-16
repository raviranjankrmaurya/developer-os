-- ============================================================================
-- V10 — Per-owner uniqueness
--
-- Two users must both be able to have a skill called "Java", and both must be
-- able to use the slug "portfolio". The original constraints were global
-- because there was only one owner.
--
-- The indexes are partial (WHERE user_id IS NOT NULL) so the legacy rows, which
-- are still unowned until the back-fill runs, keep their current behaviour.
-- ============================================================================

-- Inline UNIQUE in V1 produced the default PostgreSQL names below.
ALTER TABLE skills   DROP CONSTRAINT IF EXISTS skills_name_key;
ALTER TABLE projects DROP CONSTRAINT IF EXISTS projects_slug_key;

-- If the schema was created by Hibernate instead of Flyway, the constraint names are generated
-- (uk_<hash>) and the statements above do nothing. Find them with:
--   SELECT conname, conrelid::regclass FROM pg_constraint
--    WHERE contype = 'u' AND conrelid IN ('skills'::regclass, 'projects'::regclass);

CREATE UNIQUE INDEX IF NOT EXISTS ux_skills_owner_name
    ON skills (user_id, LOWER(name)) WHERE user_id IS NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_projects_owner_slug
    ON projects (user_id, slug) WHERE user_id IS NOT NULL;

-- One profile per owner.
CREATE UNIQUE INDEX IF NOT EXISTS ux_profiles_owner
    ON profiles (user_id) WHERE user_id IS NOT NULL;

-- Ordering indexes the dashboard lists by.
CREATE INDEX IF NOT EXISTS ix_experiences_owner_order ON experiences (user_id, display_order);
CREATE INDEX IF NOT EXISTS ix_education_owner_order   ON education (user_id, display_order);
CREATE INDEX IF NOT EXISTS ix_skills_owner_order      ON skills (user_id, display_order);
CREATE INDEX IF NOT EXISTS ix_achievements_owner_order ON achievements (user_id, display_order);
CREATE INDEX IF NOT EXISTS ix_certifications_owner_order ON certifications (user_id, display_order);
