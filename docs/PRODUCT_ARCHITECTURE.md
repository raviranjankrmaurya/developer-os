# Product Architecture — Raviranjan.OS

Phase 0 document. Everything here was read from the code in this repository at `3a5a2ac`.
No code was changed in this phase.

## 1. What exists today

A **single-owner developer operating system**: one administrator owns the only portfolio in the
system, edits it through an admin CMS, and the public site renders that one person's content.

| Layer | Reality |
|---|---|
| Public site | `frontend/public/index.html` + `main_app.js` (1,111 + ~5,000 lines): one hand-built portfolio page, dark/light, no template concept (`grep -c template main_app.js` → 0) |
| Admin panel | `frontend/public/admin_cms.html` + `admin_app.js` (2,721 lines): **25 views** — dashboard telemetry, profile, homepage builder, site settings, projects, project editor, lab, skills, career, achievements, DSA, writing, research, integrations, CRM, analytics, audit log |
| Backend | Spring Boot 3.3.4 / Java 21: **21 controllers**, **42 entities**, **18 `/api/admin/**` endpoints**, 16 test classes |
| Auth | `AdminUser` only. There is no `User` entity and **no registration endpoint** (`AuthController` has login and refresh, not signup). Refresh tokens exist |
| Data ownership | **None.** No content table has an owner column; every row belongs to "the site" |
| Migrations | 8 files, V1–V7 — **with two `V5` files**: `V5__contact_intelligence_and_moderation.sql` and `V5__enhanced_notifications_and_events.sql` |
| Cache | Redis, optional (`spring.cache.type` falls back to an in-process cache) |
| Deploy | `docker-compose.yml`, Dockerfile, Render/Vercel; frontend is static files |

## 2. Target product

A **multi-user SaaS** with three distinct surfaces:

1. **User dashboard** — the current admin panel, re-scoped so each user sees only their own rows.
   Same look, same modules, one account per person.
2. **Public portfolio** at `/u/{username}` — the current public site becomes the **first template**.
   A user picks a template in Settings → Templates and their content is re-rendered; the data never
   moves.
3. **Platform admin** at `/super-admin` — a separate surface for the product owner: list users,
   suspend, change role, see plans and usage. Not reachable by an ordinary user.

Billing, marketplace and AI quotas come **after** ownership and security are correct.

## 3. Gap analysis

### 3.1 Blocking defects (must be fixed before anything ships)

| # | Defect | Evidence | Why it blocks |
|---|---|---|---|
| B1 | **Duplicate Flyway version** | `V5__contact_intelligence_and_moderation.sql` and `V5__enhanced_notifications_and_events.sql` | Flyway refuses to start: `Found more than one migration with version 5`. The schema can never be managed by migrations until this is resolved |
| B2 | **Default JWT secret committed** | `application.yml:52` — `secret: ${JWT_SECRET:404E635266556A58…}` | Anyone with the repository can mint a valid token for any deployment that did not override `JWT_SECRET` |
| B3 | **Default database password** | `application.yml:19` — `${SPRING_DATASOURCE_PASSWORD:postgrespassword}` | A misconfigured deploy silently starts against a guessable password |
| B4 | **CORS defaults to `*`** | `SecurityConfig:38` — `@Value("${app.cors.allowed-origins:*}")` | Any origin can call the API with credentials |
| B5 | **No user model** | only `AdminUser` + `AdminCredentialOtp` | There is nobody to own content, so multi-tenancy cannot begin |

### 3.2 Multi-user gaps

| Area | State | Work needed |
|---|---|---|
| Registration, email verification, password reset | absent | new account module |
| Owner column on content | absent on all 42 entities | `user_id` on every content table + backfill for the existing owner |
| Admin panel scoping | 18 `/api/admin/**` endpoints are global | either scope them or add `/api/v1/me/**` and rewire the panel |
| Public site | one hardcoded person | resolve portfolio by username, render from that user's rows |
| Template switching | none | template registry + per-user selection + renderer |
| Super-admin | none | separate role, separate surface, user management |

### 3.3 Security issues beyond the blockers

- **No rate limiting** on login or the public AI endpoints.
- **No ownership checks anywhere** — by construction, because there is no owner.
- **Admin panel is a single credential**: one account, no roles, no audit of who changed what
  beyond `AuditAspect`.
- **Contact/CRM data** (`ContactInquiry`) is global and will leak between users the moment there is
  more than one.
- **No account enumeration protection** to review in login (single account today, so it was never a
  concern).
- **Credentials stored via `CredentialEncryptionService`** — needs a review of the key source before
  users store their own integration tokens.

### 3.4 Quality

- 16 test classes for 42 entities and 21 controllers — thin coverage, and none of it about ownership
  because ownership does not exist.
- Frontend is 11.5k lines of vanilla JS in two files; no component boundaries, no tests.
- `docs/BACKEND_REVIEW.md` and `docs/CACHE_ARCHITECTURE.md` predate this phase and describe the
  single-owner design.

## 4. Design decisions this phase proposes

1. **Reuse, do not rewrite.** The admin panel becomes the user dashboard with its markup intact;
   only the fetch URLs and the auth guard change. The public site becomes template `reference`.
2. **Ownership is enforced in the service layer, from the authenticated principal.** No endpoint
   accepts a `userId` from the request body.
3. **A foreign row answers 404, not 403** — the API should not confirm that somebody else's row
   exists.
4. **Publishing is a snapshot.** A user's public page renders from a stored snapshot, so editing a
   draft never changes what a visitor sees, and unpublishing is one operation.
5. **Two separate admin concepts.** The platform operator (`ROLE_SUPER_ADMIN`) is not a portfolio
   user with extra menus; it is a different surface with different data.
6. **Billing last.** Entitlements are meaningless until ownership is correct.
