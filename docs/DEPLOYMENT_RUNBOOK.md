# Deployment Runbook

## Topology

| Piece | Host | Notes |
|---|---|---|
| `web/` | Netlify | Next.js App Router with `@netlify/plugin-nextjs`; base directory `web` |
| `backend/` | Render | Spring Boot container, profile `prod` |
| Database | Neon | PostgreSQL; Flyway owns the schema once adopted |
| Cache | Upstash Redis | optional; the app falls back to an in-process cache |

## Deploying the frontend

1. Netlify must deploy **`main`**. Check Deploys → the branch and commit hash.
2. Environment: `API_BASE`, `NEXT_PUBLIC_API_BASE`, `NEXT_PUBLIC_SITE_URL`.
   `NEXT_PUBLIC_*` values are inlined at build time — a change needs **Clear cache and deploy**.
3. After the deploy, verify in this order:
   - `/` shows the landing page (the footer carries a `web vX · date` stamp — read it)
   - `/sitemap.xml` starts with `<loc>https://` and has no empty `<loc>`
   - `/robots.txt` ends with an absolute `Sitemap:` line
   - `/pricing` and `/features` render

## Deploying the backend

1. Render → Environment: `SPRING_PROFILES_ACTIVE=prod`, `JWT_SECRET`, `SPRING_DATASOURCE_*`,
   `APP_CORS_ALLOWED_ORIGINS`, `APP_PUBLIC_BASE_URL`.
2. Deploy, then read the log for:
   - `The following 1 profile is active: "prod"` (a `dev` profile here means the env var is missing)
   - Flyway: `Successfully applied N migrations` or `up to date`
   - `Tomcat started on port 8080`
3. `GET /actuator/health` → `{"status":"UP"}`.

## Adopting Flyway on an existing database

A database Hibernate created already contains every table V1–V14 builds. Baselining at 0 makes
Flyway replay V1 and fail with `relation "roles" already exists`.

1. Drop the failed history: `DROP TABLE IF EXISTS flyway_schema_history;`
2. `FLYWAY_ENABLED=true`, `HIBERNATE_DDL_AUTO=update`, `FLYWAY_BASELINE_VERSION=14`
3. Deploy; Flyway records the schema as applied and runs only V15 and later.
4. Once healthy, set `HIBERNATE_DDL_AUTO=validate`.

A genuinely empty database needs none of this: Flyway runs V1–V15 from scratch.

## Rollback

Frontend: Netlify → Deploys → the previous successful deploy → **Publish deploy**.
Backend: Render → Deploys → the previous successful deploy → **Redeploy**. The database is not
rolled back by that; a schema change needs its own reverse migration or a restore.

## Smoke test

Register → code verification → login → add a project → publish → open `/u/<username>` in a private
window → unpublish → confirm 404.
