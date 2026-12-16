# Database Architecture — Raviranjan.OS

## 1. Current state

- 42 JPA entities, 21 repositories, PostgreSQL.
- Schema is **not** managed by Flyway: `spring.flyway.enabled: false` and
  `hibernate.ddl-auto: ${HIBERNATE_DDL_AUTO:update}`. Hibernate mutates the live schema.
- A second, competing schema path exists: `DatabaseSeeder` executes raw `ALTER TABLE ... ADD COLUMN
  IF NOT EXISTS` statements through `JdbcTemplate` on every startup.
- 8 Flyway files exist in `src/main/resources/db/migration`, never executed.

### Migration reconciliation (Phase 1)

Two files both claimed version 5, which makes Flyway refuse to start:

```
V5__contact_intelligence_and_moderation.sql
V5__enhanced_notifications_and_events.sql   <-- duplicate
```

Renumbered to a single ascending sequence:

```
V1__init_schema.sql
V2__seed_data.sql
V3__developer_activity_and_integrations.sql
V4__ai_assistant_and_rag.sql
V5__contact_intelligence_and_moderation.sql
V6__enhanced_notifications_and_events.sql
V7__seed_dynamic_cms_content.sql
V8__seed_initial_projects.sql
```

`V2__seed_data.sql` no longer inserts an administrator row with a published password hash.

Flyway is wired but **opt-in** (`FLYWAY_ENABLED`, default false; true in the `prod` profile with
`baseline-on-migrate: true`, `baseline-version: 0`). Enabling it against a database whose schema
was built by Hibernate requires a rehearsal — see DEPLOYMENT_GUIDE.md.

## 2. Entity inventory and ownership

| Group | Entities | Owner column |
|---|---|---|
| Identity | `AdminUser`, `Role`, `Permission`, `AdminCredentialOtp` | n/a (single admin) |
| Profile | `Profile`, `SocialLink` | none — singleton |
| Content | `Project`, `ProjectMilestone`, `ProjectTask`, `ProjectDecision`, `ProjectChangelog`, `Article`, `ArticleTag`, `Research`, `ResearchTag`, `LabExperiment`, `ContributionStory`, `HomepageSection`, `SiteSetting` | none |
| Career | `Experience`, `Education`, `Skill`, `SkillCategory`, `Achievement`, `Certification` | none |
| Activity | `DeveloperActivity`, `GitHubRepository`, `GitHubCommit`, `GitHubPullRequest`, `LeetCodeProfile`, `GfgProfile`, `DsaProblem`, `DsaNote`, `IntegrationAccount`, `IntegrationSyncLog` | none |
| CRM / Ops | `ContactInquiry`, `Notification`, `AuditLog`, `AnalyticsEvent`, `AiConfiguration`, `AiKnowledgeChunk`, `AiQueryLog` | none |

**There is no `user_id` in the schema.** Every table above is global. This is the single most
important fact for Phase 2.

## 2a. Landed in V9 (Phase 2)

Created: `users`, `user_account_roles`, `refresh_tokens`, `email_verification_tokens`,
`password_reset_tokens`, and `ROLE_USER`.

Added `user_id UUID REFERENCES users(id)` (nullable) plus an index to `projects`, `experiences`,
`education`, `skills`, `achievements`, `certifications`, `articles`, `research`,
`lab_experiments`, `profiles`.

The column is nullable **on purpose**: the back-fill needs to know which account owns the existing
single-tenant content, so it is an explicit operator step documented at the top of
`V9__multi_user_foundation.sql`. Until it runs, rows with `user_id IS NULL` are the legacy public
content. Making the columns `NOT NULL` is a later migration, after the back-fill.

Mapped in the entity layer so far: `projects`, `profiles`, `experiences`, `education`, `skills`,
`achievements`, `certifications`. `articles`, `research` and `lab_experiments` still have the
column but no mapping (Phase 3C).

### V10 — per-owner uniqueness

`skills.name` and `projects.slug` were globally unique because there was one owner. V10 drops
those constraints and replaces them with partial unique indexes on `(user_id, name)` /
`(user_id, slug)` where `user_id IS NOT NULL`, plus a unique index on `profiles (user_id)` so an
owner cannot end up with two profiles. Legacy unowned rows keep the old behaviour.

### Public reads

Public list endpoints now select `user_id IS NULL` rows only (`experiences`, `education`,
`achievements`, `certifications`, `projects`) and the public profile resolves to the unowned row,
falling back to the first profile once the back-fill assigns it. `skills` are filtered in the
mapper because a category is shared across owners. Without this, one owner's content would appear
on the single-tenant public site.

## 2b. Landed in V11 (Phase 4)

```
portfolios(id, user_id UNIQUE, status, current_version, published_at, unpublished_at, …)
portfolio_publications(id, portfolio_id, user_id, version, snapshot TEXT, published_at, …)
  UNIQUE (portfolio_id, version)
```

`snapshot` is the JSON of the published portfolio. The public route reads it and nothing else, so a
draft edit cannot change what a visitor sees. Publications are append-only: unpublishing flips the
portfolio status and keeps the history, so republishing produces version 2 rather than rewriting
version 1.

## 2c. Landed in V12 (Phase 5)

```
templates(id, slug UNIQUE, name, description, category, status, sort_order, price_cents,
          current_version, …)
user_template_preferences(id, user_id UNIQUE, template_id, …)
media_assets(id, user_id, kind, storage_key, original_name, mime_type, bytes, width, height,
             deleted_at, …)
```

`templates` is seeded both by the migration and, for a Hibernate-managed schema, by
`TemplateServiceImpl.ensureCatalog()` at startup — otherwise a deployment without Flyway would
render an empty template picker.

Media rows hold metadata only; the bytes live in storage. Deleting an asset is a soft delete plus
an immediate file removal, so the audit trail survives while the file is gone.

## 2d. Landed in V13 (Phase 6)

```
subscription_plans(id, code UNIQUE, price_cents, billing_interval, period_days, active, …)
subscriptions(id, user_id, plan_id, status, provider, provider_ref, current_period_end,
              cancelled_at, …)
transactions(id, user_id, kind, status, provider, provider_ref UNIQUE, amount_cents, currency,
             template_slug, plan_code, …)
template_purchases(id, user_id, template_id, transaction_id, …)   UNIQUE (user_id, template_id)
entitlements(id, user_id, template_id, source, expires_at, …)
```

The entitlement rule lives in one column: `expires_at IS NULL` means permanent, which is exactly
what a purchase grants. `transactions.provider_ref` is unique, which is what makes a repeated
webhook harmless.

`billing_interval` is named explicitly because `interval` is a reserved word in H2 and a type name
in PostgreSQL — the first test run failed on the generated DDL, not on the logic.

## 2e. Landed in V14 (Phase 7)

```
ai_suggestions(id, user_id, feature, target_id, content, status, model, decided_at, …)
ai_usage_events(id, user_id, feature, model, input_chars, output_chars, cost_micros, …)
```

`status` is the safety property: a suggestion is `PENDING` until the owner accepts or discards it,
and only `accept` writes to `profiles` or `projects`. `ai_usage_events` is one row per request,
which is what the rolling-24-hour quota counts and what a cost report would read.

## 3. Target schema (Phase 3+)

New tables:

```
users(id, email citext UNIQUE, username citext UNIQUE, password_hash, status,
      email_verified_at, last_login_at, created_at, updated_at, deleted_at)
user_roles(user_id, role_id)              -- exists for admins; extend, do not duplicate
permissions, role_permissions             -- exists partially
portfolios(id, user_id, username_slug, template_id, status, published_at)
portfolio_publications(id, portfolio_id, version, snapshot jsonb, published_by, published_at)
templates(id, slug, name, category, price_cents, status)
template_versions(id, template_id, version, compatibility)
user_template_preferences(user_id, template_id, settings jsonb)
template_purchases(id, user_id, template_id, transaction_id, granted_at)
subscription_plans(id, code, price_cents, interval)
subscriptions(id, user_id, plan_id, status, current_period_end)
transactions(id, user_id, provider, provider_ref UNIQUE, amount_cents, status)
entitlements(id, user_id, template_id, source, expires_at)
media_assets(id, user_id, kind, storage_key, mime, bytes, width, height)
```

Changes to existing tables: add `user_id UUID NOT NULL REFERENCES users(id)` to `profiles`,
`projects`, `experiences`, `education`, `skills`, `achievements`, `certifications`,
`social_links`, `articles`, `research`, `lab_experiments`, `media`-related columns.

### Migration order (must be rehearsed on a copy first)

1. Create `users`, seed one row for the current owner.
2. `ADD COLUMN user_id UUID NULL` on each content table.
3. `UPDATE ... SET user_id = <owner>` — the whole existing dataset belongs to the owner.
4. `ALTER COLUMN user_id SET NOT NULL`, add FK + index.
5. Replace unique constraints that were global (e.g. project `slug`) with `(user_id, slug)`.
6. Only then enable Flyway and switch `ddl-auto` to `validate`.

## 4. Conventions to adopt

- Ownership derived from `SecurityContextHolder`, never from a request body or query parameter.
- Every finder that returns user content takes the owner id as its first argument.
- Soft delete (`deleted_at`) for anything a user created; hard delete only via a retention job.
- Unique constraints: `users.email`, `users.username`, `(user_id, slug)` for content,
  `transactions.provider_ref` for idempotency.
- Indexes: `(user_id, display_order)` for ordered lists, `(user_id, created_at DESC)` for feeds,
  `(portfolio_id, occurred_at)` for analytics.
- Monetary values as integer minor units; never floats.
- Timestamps `timestamptz`, generated in the database.

## 5. Risks

1. Enabling Flyway on a Hibernate-managed database will fail on existing objects unless it is
   baselined at the correct version. Rehearse on a restore of production.
2. `DatabaseSeeder` DDL must be retired in the same release that enables Flyway, or the two paths
   will fight.
3. `ddl-auto: update` must become `validate` in production; otherwise a future entity rename
   silently drops a column's data.
