# Deployment Guide — Raviranjan.OS

## 1. Current topology

| Component | Where | Notes |
|---|---|---|
| Frontend | Vercel | static `frontend/public`, `vercel.json` rewrites `/api/*` to the Render host |
| Backend | Render (Docker, `backend/Dockerfile`) | Spring Boot, port from `$PORT` |
| Database | Neon PostgreSQL | `SPRING_DATASOURCE_URL` with `sslmode=require` |
| Cache / events | Upstash Redis | `SPRING_DATA_REDIS_*`, SSL enabled |
| Object storage | none yet | images are URLs only |
| E-mail | none yet | OTP is stored in the DB, not sent |

`docker-compose.yml` provides a full local stack: `postgres`, `redis`, `backend`, `frontend`.

## 2. Environment variables

Required:

| Variable | Purpose |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` on Render; `dev` locally |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://...?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME` / `_PASSWORD` | database credentials |
| `JWT_SECRET` | `openssl rand -base64 48` — startup fails without it outside `dev` |
| `APP_CORS_ALLOWED_ORIGINS` | exact frontend origin(s), comma-separated |
| `SPRING_DATA_REDIS_HOST` / `_PORT` / `_PASSWORD` | Redis / Upstash |
| `SPRING_DATA_REDIS_SSL_ENABLED` | `true` for Upstash |

Optional / feature-scoped:

| Variable | Purpose |
|---|---|
| `ADMIN_BOOTSTRAP_USERNAME`, `_PASSWORD`, `_EMAIL`, `_RECOVERY_EMAIL`, `_MOBILE` | first administrator, used only when the table is empty |
| `GEMINI_API_KEY` | AI assistant |
| `GITHUB_API_TOKEN`, `GITHUB_USERNAME`, `LEETCODE_USERNAME`, `GFG_USERNAME` | telemetry sync |
| `FLYWAY_ENABLED` | `true` to let Flyway own the schema (see §4) |
| `HIBERNATE_DDL_AUTO` | `validate` in production |
| `APP_SEED_DEMO_CONTENT` | set `false` once real content exists |
| `CONTACT_RATE_LIMIT_MAX`, `CONTACT_RATE_LIMIT_WINDOW_SECONDS` | contact form limits |
| `APP_PUBLIC_BASE_URL` | base URL used in verification and password-reset links |
| `APP_DEV_TUNNEL_ENABLED` | leave `false`; the tunnel bypasses the security filter chain |
| `APP_AUTH_EXPOSE_TOKENS` | leave `false`; dev only |

Never commit a real `.env`. `config.env` and `.env` are git-ignored; `config.env.example` is the
template and contains no secrets.

## 3. Profiles

`application.yml` defaults to `dev`; override with `SPRING_PROFILES_ACTIVE`.

- `dev` (`application-dev.yml`): insecure JWT default allowed (an ephemeral key is generated),
  Flyway off, `ddl-auto: update`.
- `prod` (`application-prod.yml`): JWT secret required, datasource required (no localhost
  fallback), `ddl-auto: validate`, Flyway on, `open-in-view: false`, actuator limited to
  `health`, health details hidden.

**First production boot checklist**

1. Set every required variable above.
2. Set `SPRING_PROFILES_ACTIVE=prod`.
3. Confirm the app starts (it will refuse to start on missing/insecure configuration — that is the
   intended behaviour).
4. Create the administrator with `ADMIN_BOOTSTRAP_*`, then remove `ADMIN_BOOTSTRAP_PASSWORD`.
5. Verify `GET /actuator/health` returns `UP` and that `GET /api/admin/projects` without a token
   returns 401.

## 4. Enabling Flyway (do this on a rehearsal database first)

The live schema was created by Hibernate, so Flyway must be baselined, not applied blindly.

1. Take a backup / snapshot of the Neon database.
2. Restore it into a separate database.
3. On the copy: `spring.flyway.enabled=true`, `baseline-on-migrate=true`, `baseline-version=0`,
   `ddl-auto=validate`, and start. Flyway will baseline and then attempt V1–V8; expect failures on
   objects Hibernate already created.
4. Reconcile: either mark V1–V8 as already applied
   (`flyway repair` / insert into `flyway_schema_history` with the right checksums) or regenerate
   the migration set from the actual schema. **Do not** hand-edit applied migration files once a
   database has recorded their checksums.
5. Once the copy starts cleanly with `validate`, retire the raw DDL in `DatabaseSeeder`.
6. Only then repeat on production, with a fresh backup.

Until step 6, keep `FLYWAY_ENABLED=false` outside the `prod` profile and keep `ddl-auto` as it is.

## 4a. Enabling the multi-user tables

`V9__multi_user_foundation.sql` is additive and safe to apply, but it is only reached when Flyway
is enabled (§4). Until then the tables are created by Hibernate's `ddl-auto: update` in the `dev`
profile, which is what the current Render deployment does.

After the migration, back-fill ownership of the existing content by following the comment block at
the top of the file: register the owner account, run the `UPDATE ... SET user_id = :owner_id`
statements, then add the `NOT NULL` migration. Do not skip the middle step — the application
enforces ownership on every read and write, so unattached rows are treated as legacy public
content.

## 4b. Per-owner uniqueness migration

`V10__per_owner_uniqueness.sql` drops the global unique constraints on `skills.name` and
`projects.slug` and replaces them with partial unique indexes scoped to the owner. On a
Flyway-managed schema the constraint names are `skills_name_key` and `projects_slug_key`; on a
Hibernate-created schema they are generated (`uk_<hash>`) and the `DROP ... IF EXISTS` statements
will not match — the file includes the query to find the real names before running it.

## 4c. Deploying the dashboard (`web/`)

`web/` is a separate Vercel project; `frontend/` keeps serving the current public site until the
cutover.

1. Framework preset: Next.js. Root directory: `web`.
2. Rewrite `/api/:path*` to the Render backend in the project's `vercel.json`, the same rule
   `frontend/vercel.json` uses. Next does no proxying of its own in production.
3. For a local production-mode run, set `API_PROXY_TARGET` **at build time** — `next build` bakes
   the rewrite into the route manifest, so setting it only at `next start` has no effect.
4. `npm run build` must pass; the app typechecks with `tsc --noEmit`.

## 4d. Public portfolio deployment

The dashboard app serves the public portfolios, so `web/` needs two more variables:

| Variable | Purpose |
|---|---|
| `API_BASE` | absolute backend URL used by **server-side** fetches (metadata, snapshot, sitemap). A relative path cannot be fetched from the server. |
| `NEXT_PUBLIC_SITE_URL` | public origin, used for canonical URLs, Open Graph, `sitemap.xml` and `robots.txt` |

`/u/[username]` is a dynamic route (`force-dynamic`), so nothing is fetched at build time and a
build never depends on the API being up. `sitemap.xml` and `robots.txt` are generated per request
from `/api/public/portfolios/sitemap`.

## 4e. Media storage

The default is local disk (`APP_MEDIA_ROOT`, default `./data/media`), which is enough for a single
instance and for development. **A multi-instance deployment must use object storage** — a file
written on one Render instance is not visible to another, and the local directory does not survive
a redeploy on most platforms.

To switch, register another `MediaStorage` bean (S3, R2, Cloudinary). Nothing above that interface
knows where the bytes live: the service stores a key and the public route streams the object.

Multipart limits are set in `application.yml` (`max-file-size: 5MB`, `max-request-size: 6MB`); the
service enforces the same cap independently, so raising the framework limit does not raise the
product limit.

## 4f. Billing

| Variable | Purpose |
|---|---|
| `APP_BILLING_WEBHOOK_SECRET` | **Required** for any webhook to be accepted. Without it every callback is refused |
| `APP_BILLING_SANDBOX_CONFIRM` | Development only. Hard-disabled in the `prod` profile |

The only provider implemented is the sandbox: it hands back a local checkout URL and verifies
webhooks with an HMAC of the raw body. No money can move until a real provider bean is registered.
When it is, point the provider's webhook at
`https://<api-host>/api/public/billing/webhook/<provider-name>` and set the same secret.

## 4g. AI Studio

| Variable | Purpose |
|---|---|
| `GEMINI_API_KEY` | Required for drafting. Without it the endpoint answers 400 and the UI says so |
| `APP_AI_DAILY_LIMIT` | Requests per rolling 24 hours, default 20 |
| `APP_AI_COST_MICROS_PER_1K_CHARS` | Cost rate for the usage log. 0 (the default) means "unknown", not "free" |

The AI Studio and the public assistant share the same key and the same `ai_configuration` row, but
they are separate code paths: the assistant answers visitors, the studio drafts content for the
owner.

## 4h. CI and the checks it runs

`.github/workflows/ci.yml` runs on every push to `main` or `feature/**` and on every pull request:

| Job | What it proves |
|---|---|
| Backend | `bash scripts/check-migrations.sh` then `mvn -B verify` on JDK 21 |
| Frontend | `npm ci`, `tsc --noEmit`, `next build` |
| Secret scan | gitleaks over the full history |

The frontend build runs with `API_BASE` pointing at a dead address on purpose: the public routes are
dynamic, so a build must never depend on a running backend. If that ever changes, CI will say so.

Run the migration check locally before touching `db/migration`:

```bash
bash scripts/check-migrations.sh
```

## 5. Health, readiness, liveness

Spring Actuator is present. In `prod` only `health` is exposed, with details hidden, and probes are
enabled: `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`.
Render should use `/actuator/health` as its health check path.

Components include `db`, `redis`, `diskSpace` and `mediaStorage`. The last one is this application's
own: it fails when `APP_MEDIA_ROOT` is missing or not writable, so a broken upload path is caught by
the health check rather than by the first user who tries to add a photo.

Every response carries `X-Request-Id`; the same value appears in the log line for that request.
Ask for it when someone reports an error.

## 6. Logging and monitoring

- Logging is Spring Boot default (console). Structured JSON logging is not configured yet —
  required before the multi-user launch (spec §20).
- No error monitoring (Sentry or equivalent) is wired.
- No log shipping; Render retains logs for a limited window.

## 7. Backups

1. Enable Neon point-in-time restore on the production branch.
2. Take a logical backup (`pg_dump`) before every schema migration.
3. Rehearse a restore quarterly into a scratch database and record the time it took.

## 8. Rollback

- Application: redeploy the previous Render release (image-based, so rollback is immediate).
- Schema: **there is no automatic down-migration.** Any destructive change must be preceded by a
  backup and a written reverse plan. Additive changes (new nullable column) are the default for
  this reason.
- Frontend: Vercel keeps previous deployments; promote the last good one.

## 9. Local development

```bash
docker compose up --build -d
# backend  http://localhost:8080
# frontend http://localhost:3000
# swagger  http://localhost:8080/swagger-ui.html
```

Without Docker, this sandbox path works for backend verification:

```bash
export JAVA_HOME=<jdk21>
mvn -B -s <settings-with-proxy>.xml -DskipTests compile
mvn -B -s <settings-with-proxy>.xml test
```

The suite currently reports 61 tests with 0 failures and 8 pre-existing `@WebMvcTest` slice
errors (see IMPLEMENTATION_PLAN.md, Phase 8).

## 10. CI (missing — Phase 8)

There is no `.github/workflows`. Minimum viable pipeline:

```yaml
on: [push, pull_request]
jobs:
  backend:
    steps:
      - checkout
      - setup-java 21 (temurin)
      - mvn -B verify
  frontend:
    steps:
      - checkout
      - setup-node 20
      - npm ci && npm run build
```

Add secret scanning (`gitleaks`) and dependency review. Gate merges on a green suite once the 8
slice errors are fixed.
