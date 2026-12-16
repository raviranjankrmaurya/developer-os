# Product Architecture — Raviranjan.OS

Status: Phase 0 audit of `main` @ `3a5a2ac`, before Phase 1 changes.
Every statement below was read from the code, not from the README.

## 1. What the repository actually is today

A **single-tenant personal developer platform**: one public portfolio + one admin CMS + a set of
external telemetry integrations. It is not a multi-user product, and it is not a portfolio *builder*.

| Layer | Reality |
|---|---|
| Backend | Spring Boot 3.3.4, Java 21, 252 source files, ~18,300 lines |
| Persistence | PostgreSQL via Spring Data JPA, 42 entities, 21 repositories |
| Cache / events | Redis (cache + SSE pub/sub) |
| Frontend | Static HTML + vanilla JS served by `frontend/server.js` (Node, no framework), ~11,500 lines in `public/` |
| Deployment | Backend on Render, frontend on Vercel, Neon PostgreSQL, Upstash Redis |
| Tests | 16 test classes, 53 tests, no CI workflow |
| Migrations | 8 Flyway files, **Flyway disabled**, schema owned by `hibernate.ddl-auto: update` |

### Two frontends now exist (Phase 3B)

- `frontend/` — the deployed static site (HTML + vanilla JS + `server.js`). Unchanged.
- `web/` — the new Next.js App Router + TypeScript dashboard for portfolio owners. It is not
  deployed yet; `frontend/` remains the live surface until the cutover.

### The original frontend is not React/Next.js

`frontend/package.json` has no `next`, `react` or `typescript` dependency. It declares only
`clsx` and `tailwind-merge`, and its `dev`/`start` script runs `node server.js`, a hand-written
static file server. `frontend/app/(admin)/admin/page.tsx` and `layout.tsx` are orphaned: nothing
builds or serves them. Any plan that assumes a Next.js app directory is wrong.

### Request paths today

```
Browser ──> Vercel (static + /api/* rewrite) ──> Render (Spring Boot) ──> Neon PostgreSQL
                                                        │                 └─> Upstash Redis
                                                        ├─> GitHub / LeetCode / GFG APIs (sync worker)
                                                        └─> Google Gemini (AI assistant)
```

`frontend/vercel.json` rewrites `/api/:path*` to a hardcoded Render hostname
(`raviranjan-os-backend.onrender.com`). There is also a self-hosted path: `docker-compose.yml`
runs `postgres`, `redis`, `backend`, `frontend`.

## 2. Module map (packages as they exist)

`auth` · `config` · `controller` · `domain/entity` · `domain/enums` · `dto/*` · `event` · `exception`
· `integration/{github,leetcode,gfg,whatsapp}` · `mapper` · `realtime` · `repository` · `security`
· `service` + `service/impl` · `service/notification` · `ai`

The spec asks for modules named `profiles`, `portfolio`, `projects`, `templates`, `publishing`,
`billing`, `subscriptions`, `entitlements`, `media`, `analytics`, `admin`, `audit`, `users`.
Of these, only `analytics` (events), `admin` (controllers) and `audit` (logs) exist in any form.
`templates`, `publishing`, `billing`, `subscriptions`, `entitlements` and `media` do not exist at all.

## 3. The structural gap that defines Phase 2–4

There is **no user_id anywhere in the entity layer**. Verified by search across
`domain/entity/`: zero owner columns, zero `@ManyToOne` to a user.

Consequences:

1. `Profile` is a singleton row. `ProfileController.getPublicProfile()` returns *the* profile.
2. `Project`, `Experience`, `Education`, `Skill`, `Achievement`, `Certification`, `Article`,
   `Research`, `LabExperiment` are global tables with no owner.
3. The only account entity is `AdminUser` — an administrator, not a user.
4. Public routes (`/api/projects`, `/api/profile`, ...) are global reads, and admin routes are
   global writes. Nothing is scoped, so nothing can be isolated.

This is why "make it multi-user" is not a refactor: it is a new foundation (users, ownership,
scoping, publishing) with the existing tables re-parented onto it.

## 4. Feature inventory against the specification

| Spec area | State in repo |
|---|---|
| Public portfolio | Exists, single-tenant, hardcoded design |
| Admin CMS | Exists and is substantial (projects, articles, research, lab, skills, career, CRM, integrations, AI config) |
| Auth | Single admin, JWT + refresh, OTP credential recovery, rate limiting, lockout |
| Multi-user accounts | Absent |
| User dashboard | Absent (admin CMS only) |
| `/u/{username}` public engine | Absent |
| Templates / marketplace | Absent |
| Billing / subscriptions / entitlements | Absent |
| Media library | Partial: URL fields only, no upload pipeline |
| SEO | Partial: per-page metadata in HTML, no per-portfolio generation, no sitemap |
| Analytics | Event tracking exists; dashboards are admin-only |
| AI | Exists: Gemini-backed RAG assistant over portfolio content, streaming, query logs |
| Super admin panel | Exists as `/admin` (`admin_cms.html`) |
| Audit logs | Exists (`AuditLog`, `AuditAspect`) |

## 5. Target architecture (recommended)

Keep the modular monolith. Do not rewrite the backend.

```
com.raviranjan.os
  platform/        # cross-cutting: security, audit, tenancy, config
  identity/        # users, roles, permissions, sessions, verification
  portfolio/       # profile, projects, experience, education, skills, achievements, media
  publishing/      # drafts, versions, publications, public renderer, SEO
  templates/       # registry, versions, compatibility
  billing/         # plans, purchases, subscriptions, entitlements, webhooks
  admin/           # super-admin modules
  ai/              # existing assistant, extended with usage limits
```

Frontend: **migrate to Next.js App Router + TypeScript as a deliberate project** (see
IMPLEMENTATION_PLAN.md, Phase 3). Reason: per-user public portfolios need server-side rendering
and per-request metadata (`generateMetadata`, Open Graph, structured data, sitemap), which the
current static `index.html` + client-rendered JS cannot provide. The existing design system
(`design-system.css` tokens) is ported, not thrown away, and the original portfolio becomes the
first template.

## 6. Known architectural liabilities (not fixed in Phase 1)

1. `DatabaseSeeder` executes raw PostgreSQL DDL through `JdbcTemplate` at every startup — a
   parallel schema-management path that competes with Flyway.
2. `DataSourceConfig` builds its own `@Primary` DataSource, bypassing `spring.datasource.*`, and
   reads `.env` / `config.env` files from disk at runtime.
3. The frontend is duplicated: `frontend/public/*` and `backend/src/main/resources/static/*`
   hold copies of the same JS.
4. No CI: nothing runs the tests on push.
5. No pagination standard; several admin endpoints return unbounded collections.
