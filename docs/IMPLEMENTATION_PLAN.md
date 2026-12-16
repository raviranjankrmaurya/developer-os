# Implementation Plan — Raviranjan.OS

Derived from the Phase 0 audit (PRODUCT_ARCHITECTURE.md) and the master specification.
Order is dependency-driven: nothing in a later phase is built on an unproven earlier one.

Effort is indicative engineering effort, not calendar time.

## Phase 0 — Repository audit  — DONE

Delivered: this plan plus PRODUCT_ARCHITECTURE, DATABASE_ARCHITECTURE, SECURITY_ARCHITECTURE,
API_REFERENCE, DESIGN_SYSTEM and DEPLOYMENT_GUIDE.

Method: shallow clone, full read of security/config/entity/controller layers, endpoint extraction
(95 handler methods), then a real toolchain — JDK 21 + Maven 3.9.9 — to compile and test.

Baseline measured **before** any change: `mvn compile` succeeds (252 files); `mvn test` runs 53
tests with **1 failure and 8 errors**. The failure was `ContactIntelligenceAndRateLimitTest`
asserting `@PreAuthorize` on CRM admin endpoints (absent). The 8 errors were `@WebMvcTest` slice
failures: the slices need `@MockBean GfgProvider` (added to the controller since the tests were
written) and leak a JPA `entityManagerFactory` requirement into the web slice.

## Phase 1 — Security baseline  — DONE on `feature/phase1-security-baseline`

| # | Item | Status |
|---|---|---|
| 1 | Hardcoded master password `Admin@123456` in the login path | Fixed |
| 2 | Username alias that maps `raviranjan`/`raviranjankr` to the first admin row | Fixed |
| 3 | Admin account auto-created on login when those credentials are entered | Fixed |
| 4 | Startup seeding of a known administrator password, and password re-hashing of live accounts | Fixed |
| 5 | Personal e-mail/mobile hardcoded as entity defaults, DDL defaults and auth fallbacks | Fixed |
| 6 | OTP code written to the audit log in clear text | Fixed |
| 7 | JWT: public default signing key only logged, never refused | Fixed — startup now fails outside `dev` |
| 8 | CORS: property name mismatch meant the configured origins were never applied (`app.cors.*` vs `app.security.cors.*`), so `*` was always in effect | Fixed |
| 9 | Admin authorization kill-switch (`APP_SECURITY_ENFORCE_ADMIN_AUTH=false`) | Removed |
| 10 | `anyRequest().permitAll()` catch-all | Replaced with `authenticated()` (deny by default) |
| 11 | `POST /api/activity/sync` publicly triggerable | Now admin-only |
| 12 | `/api/v1/auth/me`, `/change-password` reachable without a token | Now require authentication |
| 13 | CRM admin endpoints had no method-level authorization | `@PreAuthorize` added |
| 14 | Duplicate Flyway `V5` (two files) | Renumbered to V1–V8 |
| 15 | Database fallback silently switched to a local container | Fails fast outside `dev` |
| 16 | Suspended administrator silently reactivated on login | Fixed |

Verification: `mvn compile` clean; `mvn test` → **61 tests, 0 failures**, 8 pre-existing slice
errors unchanged; 8 new tests prove the JWT fail-fast rules and the live filter chain
(anonymous access to unlisted paths, admin API, sync trigger and the old master password all 401).

Not verified in the sandbox: Flyway SQL was never executed (no PostgreSQL server available), and
no browser/UI testing was done.

## Phase 2 — Multi-user foundation  — DONE on `feature/phase2-multi-user-foundation`

Delivered:

| # | Item |
|---|---|
| 1 | `users` table + `User` entity: email, username, password hash, status, verification, lockout, soft delete |
| 2 | `ROLE_USER`; `user_account_roles` join table. Administrators keep their own table and roles |
| 3 | Registration, e-mail verification, resend, login, refresh rotation, logout, logout-all, forgot/reset password, change password, account deletion |
| 4 | Session tokens stored hashed; rotation with theft detection (a replayed token revokes the whole family) |
| 5 | `OwnershipGuard`: the caller is resolved from the security context, never from a request parameter |
| 6 | Ownership column on `projects` (+ prepared columns on the other content tables) with owner-scoped repository finders |
| 7 | Reference owned resource: `/api/v1/me/projects` CRUD, fully owner-scoped |
| 8 | The two dangerous identity fallbacks in the JWT path removed (see SECURITY_ARCHITECTURE) |
| 9 | 9 isolation tests covering the specification's critical cases |

Decisions taken (previously open):

- `AdminUser` is **not** merged into `users`. The operator and the portfolio owner are different
  identities in different tables, and a token carries a `typ` claim naming which. This keeps the
  existing admin login working untouched.
- Publishing is **not** available for user content yet. A user project is always a draft; the
  public listing and the public slug route both exclude user-owned rows. This is what stops a
  second tenant's content appearing on the current single-tenant public site before the public
  portfolio engine exists.

Remaining Phase 2 work, deliberately deferred:

- E-mail delivery is the logging `EmailSender` until a provider is configured.
- Ownership columns on the other content tables exist but are not yet mapped in their entities;
  their CRUD moves in Phase 3 together with the dashboard.
- Rate limiting for the account endpoints is still in-process (Phase 8: Redis).

Original estimate for the phase: ~3–4 weeks.

Blocking decisions to settle first: e-mail verification provider (Resend is in the spec),
username policy and reserved-word list, and whether `AdminUser` is migrated into `users` or kept
as a separate operator table.

1. `users` table: id, email (unique, citext), username (unique, case-insensitive), password_hash,
   status, email_verified_at, created_at, deleted_at. Keep `AdminUser` as an operator record and
   link it, so the existing admin login keeps working during migration.
2. `roles` / `permissions` / `user_roles` already exist — extend to `USER` and `STAFF`; add
   permission checks (`@PreAuthorize("hasPermission(...)")`), not role string checks, for anything
   the spec calls out as staff-scoped.
3. Registration, e-mail verification, login, refresh rotation, forgot/reset, change password,
   session list and revoke, account deletion (soft, with a hard-delete job).
4. Ownership: add `user_id` to every content table, backfill the existing rows to the owner
   account, then make it `NOT NULL`. This is the migration that must be rehearsed on a copy.
5. A `TenantGuard`/`OwnershipGuard` in the service layer that resolves the caller from
   `SecurityContextHolder` — never from a request parameter. Add a repository-level convention:
   every finder takes the owner id.
6. Cross-user tests as specified (A cannot read/edit/delete B's data, cannot reach B's dashboard).

## Phase 3A — Owner-scoped portfolio content  — DONE on `feature/phase3-owner-content`

The portfolio editor's whole content surface is now per-user, which is what the dashboard needs to
exist before any UI is written.

| # | Item |
|---|---|
| 1 | `user` ownership added to `Profile`, `Experience`, `Education`, `Skill`, `Achievement`, `Certification` |
| 2 | Owner-scoped repository finders for each; every finder takes the owner id |
| 3 | `OwnedPortfolioService` + `/api/v1/me/{profile,profile/social-links,experiences,education,skills,achievements,certifications}` |
| 4 | Profile row created on first access, so the dashboard never opens on a 404 |
| 5 | Social links replaced as a set (they are children of the profile, not free-standing rows) |
| 6 | Per-owner uniqueness for skill names and project slugs (V10); two users may both have "Java" |
| 7 | Public reads stopped returning other owners' rows — see SECURITY_ARCHITECTURE |
| 8 | 7 further isolation tests |

Deliberate decisions:

- Skills still need a category, and categories remain curated platform-wide. A skill without a
  category id falls back to a shared "General" category rather than being rejected.
- List items (experience, education, skills, achievements, certifications) are hard-deleted;
  projects keep their soft delete. Spec §6 asks for soft deletion "where appropriate", and a
  deleted skill has no recovery value.
- Articles, research and lab experiments are **not** in this phase: they are editorial content for
  the personal site, not part of the portfolio editor the spec describes in §9. Their `user_id`
  columns exist; their APIs are Phase 3C.

## Phase 3B — Next.js dashboard  — FIRST SLICE DONE on `feature/phase3b-next-dashboard`

A new app in `web/` (Next.js 14 App Router + TypeScript, no framework debt from the static site).
`frontend/` is untouched and still deployed, so the cutover stays a decision rather than a side
effect.

Delivered:

| # | Item |
|---|---|
| 1 | Landing, sign-in, registration and e-mail verification against `/api/v1/account` |
| 2 | Dashboard shell: sidebar per spec §8, sticky top bar, session guard, one silent refresh + retry on 401 |
| 3 | Overview with real counts and a completion score computed from the owner's own data — no placeholder metrics |
| 4 | Profile editor with identity fields and social links saved as a set |
| 5 | List editors for projects, experience, education, skills, achievements, certifications |
| 6 | One `ListEditor` component driven by a field schema, so a new section is data, not another form |
| 7 | Design tokens ported from `design-system.css` (ink canvas, one accent, Inter + JetBrains Mono), Lucide icons, no emoji-as-icon |
| 8 | `prefers-reduced-motion`, focus-visible rings, mobile layout down to 390 px |

Verified: `tsc --noEmit` clean, `next build` succeeds (15 routes), and the rendered pages were
screenshotted at 1280 px and 390 px with no console errors.

Not done yet, in priority order:

1. **Publishing UI** — blocked on Phase 4 (public portfolio engine). The dashboard states this
   instead of showing a dead button.
2. Template picker, media upload, analytics, AI studio, billing — each needs its backend phase.
3. Session storage: tokens are in `localStorage` because the API has no cookie session. Move to an
   httpOnly cookie before the dashboard handles anything sensitive.
4. Light theme, and a Storybook-style component gallery.

## Phase 3B (original estimate) — Next.js frontend and the dashboard UI  (~4–6 weeks)

1. Next.js App Router + TypeScript in `frontend/`, reusing `design-system.css` tokens as the
   base layer. Port `index.html` to the first template component so the original design is
   preserved exactly (spec: it is the reference baseline). The APIs it needs already exist
   (Phase 3A), so the UI can be built against a real backend rather than mocks.
2. Dashboard shell (sidebar/topbar per spec §8) with real data only. Every metric must be wired
   to an endpoint or shown as "not available" — no placeholder numbers.
3. CRUD screens for profile, projects, experience, education, skills, achievements,
   certifications, social links, with drag-and-drop ordering and draft/publish state.
4. Media library UI on top of the storage service from Phase 5.

## Phase 4 — Public portfolio engine  — DONE on `feature/phase4-public-portfolio`

Publishing is snapshot-based, which is what makes the rest of the phase safe: the public route
reads an immutable publication, never the live tables.

| # | Item |
|---|---|
| 1 | `portfolios` (one per user, status, version) and `portfolio_publications` (append-only snapshots) — V11 |
| 2 | `POST /api/v1/me/portfolio/publish` builds a snapshot, bumps the version, marks the portfolio published |
| 3 | `POST /api/v1/me/portfolio/unpublish`, `GET .../status` (with a real "draft has moved on" flag), `GET .../draft` |
| 4 | `GET /api/public/portfolios/{username}` serves the latest snapshot; 404 unless published |
| 5 | Preview: `GET /api/v1/me/portfolio/preview-token` issues a 30-minute signed token; `GET /api/public/portfolios/{username}/preview?token=` renders the owner's draft, `no-store` + `X-Robots-Tag: noindex` |
| 6 | `GET /api/public/portfolios/sitemap` lists published usernames |
| 7 | Next.js `/u/[username]`: SSR, per-portfolio title/description, canonical, Open Graph, Twitter card, JSON-LD `Person`, `noindex` on preview, 404 when unpublished |
| 8 | `app/sitemap.ts` and `app/robots.ts`; the dashboard and account flows are disallowed |
| 9 | Template #1 as `components/PortfolioTemplate.tsx` — consumes the snapshot only, so a template can never reach the database or run user-supplied code |
| 10 | Dashboard `/dashboard/publish`: status, publish/unpublish, open public page, preview draft |
| 11 | Projects may now be published (the Phase 3A restriction is lifted); project drafts still never reach the public page |

The test suite is **green for the first time**: 84 tests, 0 failures, 0 errors. The eight
long-standing `@WebMvcTest` errors were not a test problem — `RaviranjanOsApplication` declared
`@EnableJpaRepositories` and `@EnableJpaAuditing`, which every web slice inherits, so each slice
tried to build JPA repositories and an auditing metamodel it had no database for. Moving them into
`config/JpaConfig` fixed all eight and exposed three genuine assertion mismatches, now corrected.

## Phase 4 (original estimate)

1. `/u/{username}` SSR route, draft preview with signed preview tokens, publish/unpublish
   transactions with audit entries.
2. Per-portfolio metadata, Open Graph images, canonical URLs, JSON-LD, sitemap generation,
   `noindex` for unpublished portfolios.
3. Redis + CDN caching with per-user keys and invalidation on publish.

## Phase 5 — Templates and media  — DONE on `feature/phase5-templates-media`

**Templates.** A template is metadata in the database plus a component that ships with the
application. Both must agree: `TemplateRegistry` holds the slugs the running frontend can render,
so a row alone can never make an unknown template selectable, and no template ever carries code
supplied by a user or a seller.

| # | Item |
|---|---|
| 1 | `templates`, `user_template_preferences` — V12, plus a code-side catalogue inserted at startup so a Hibernate-managed database has a populated picker too |
| 2 | `GET /api/public/templates`, `GET/PUT /api/v1/me/template` |
| 3 | Two real templates: **reference** (the original design) and **editorial** (serif display, ruled sections, warm canvas) |
| 4 | The snapshot carries `templateSlug`, so a published page keeps the template it was published with until the owner publishes again |
| 5 | `/dashboard/design` picker, and `components/portfolio/index.tsx` as the rendering side of the registry |

**Media.** Uploads go through a storage port with a filesystem default, so the feature works with
no external account; pointing it at S3/R2/Cloudinary is a bean, not a rewrite.

| # | Item |
|---|---|
| 6 | `media_assets` — V12. Bytes never go in the database |
| 7 | `POST /api/v1/me/media` (multipart), `GET /api/v1/me/media`, `DELETE /api/v1/me/media/{id}`, `GET /api/public/media/{id}` |
| 8 | Validation by magic bytes rather than the declared content type, `ImageIO` dimension check, 5 MB cap, per-owner storage keys |
| 9 | Profile photo upload in the dashboard, filling `avatarUrl` from the returned asset |

Deferred to Phase 6+, deliberately:

- Paid templates. `templates.price_cents` exists and is rendered as "Free"; entitlements need
  billing.
- Thumbnail generation and image optimisation: the original bytes are served as uploaded.
- A media library screen (list/browse/delete); the API exists, the avatar flow is the first user.

## Phase 5 (original estimate)

1. Template registry as trusted application components (no user-supplied JS, per spec).
2. Template versions, compatibility flags, preview, pricing metadata.
3. Media: S3-compatible storage or Cloudinary, signed uploads, type/size validation, thumbnail
   generation, ownership checks on delete, CDN delivery.

## Phase 6 — Billing and entitlements  — DONE on `feature/phase6-billing`

The entitlement rule from the specification is now the code's rule: a one-time purchase grants
permanent access (`entitlements.expires_at IS NULL`), a subscription grants access until its period
end, and expiry revokes access **without touching the user's content**.

| # | Item |
|---|---|
| 1 | `subscription_plans`, `subscriptions`, `transactions`, `template_purchases`, `entitlements` — V13, plus a default `pro` plan inserted at startup for Hibernate-managed schemas |
| 2 | `PaymentProvider` port with a working **sandbox** implementation: local checkout URL and HMAC-SHA256 webhook verification. A real provider (Razorpay) is another bean, not a rewrite |
| 3 | `POST /api/v1/me/billing/templates/{slug}/checkout`, `/subscription/checkout`, `/subscription/cancel`, `GET /api/v1/me/billing` |
| 4 | `POST /api/public/billing/webhook/{provider}` — the signature is the authentication; nothing is applied unless it verifies |
| 5 | `TemplateAccessPolicy` is the one place that answers "may this user use this template", and `PUT /api/v1/me/template` returns **402** when a paid template is not entitled |
| 6 | Cancelling runs to the end of the paid period; a purchase survives a subscription ending |
| 7 | `/dashboard/billing` (subscription, purchases, access, transactions) and a sandbox checkout page so the flow can be completed without a provider |

Two design points worth knowing:

- **Idempotency is scoped to the payment event, not the transaction.** One transaction carries
  several lifecycle events (captured, cancelled, expired), so only a repeated *payment* is a
  duplicate. Getting this wrong was a real bug found by the expiry test: the expiry event was being
  swallowed by the payment's "already paid" guard.
- **The picker respects entitlements.** A paid template the owner already has access to shows "Use
  this template", not "Buy" — otherwise the UI invites a purchase the API would refuse.

Deferred, deliberately:

- **Coupons** (§18 lists them in the admin panel). The tables are not created yet; adding an unused
  table is worse than adding it with the redemption flow.
- Refunds and chargebacks: `transactions.status` has `REFUNDED`, nothing sets it yet.
- An admin billing screen: the platform operator cannot yet see other users' transactions.
- A real provider. The sandbox is a working implementation of the contract, clearly labelled in the
  UI, but no money can move until a provider bean is added and `APP_BILLING_WEBHOOK_SECRET` is set.

## Phase 6 (original estimate)

1. `subscription_plans`, `subscriptions`, `transactions`, `template_purchases`, `entitlements`,
   `coupons`.
2. Provider-agnostic payment port; server-side verification, signed webhooks, idempotency keys.
3. Entitlement resolution service: permanent purchase = permanent access; subscription = access
   only while active. Expiry must never delete user content or unpublish silently.

## Phase 7 — AI Studio  — DONE on `feature/phase7-ai-studio`

The rule from the specification is enforced by the data model: a draft is a row with status
`PENDING`, and it reaches the owner's content only when they accept it. The model never writes to a
profile or a project.

| # | Item |
|---|---|
| 1 | `ai_suggestions` and `ai_usage_events` — V14 |
| 2 | `AiTextGenerator` port with a Gemini implementation, reusing the platform's existing AI config; a separate port from the public assistant |
| 3 | Draft biography, headline and project description from the owner's **own** content only |
| 4 | `POST /api/v1/me/ai/suggestions`, `GET` the list, `POST .../{id}/accept`, `POST .../{id}/discard`, `GET /api/v1/me/ai/usage` |
| 5 | Quota: 20 requests per rolling 24 hours (`APP_AI_DAILY_LIMIT`), answered with 429 and a retry hint |
| 6 | Usage log per request (feature, model, input/output size, cost) for cost tracking |
| 7 | `/dashboard/ai`: draft, review, accept or discard, with the remaining quota and the decided history |

Honest limits:

- **Cost tracking is off by default.** `APP_AI_COST_MICROS_PER_1K_CHARS` is 0 because no rate is
  configured; the usage log records sizes either way. 0 means "unknown", not "free".
- **Skill suggestions are not implemented.** Accepting one would mean merging a list into existing
  rows, which is a different problem from writing a single field. Only the three field-targeted
  features exist, and the API rejects anything else by name.
- **No user-provided API keys.** The spec allows them; today the platform key is used.

## Phase 7 (original estimate)

Extend the existing assistant with per-user usage limits, suggestion review/approval, and cost
tracking. AI must never overwrite content without approval.

## Phase 8 — Production readiness  — FIRST SLICE DONE on `feature/phase8-production-readiness`

| # | Item |
|---|---|
| 1 | `.github/workflows/ci.yml` — backend `mvn -B verify` on JDK 21, frontend `npm ci` + typecheck + build, and a gitleaks secret scan |
| 2 | `scripts/check-migrations.sh` — fails the build on a duplicate Flyway version, which is the exact bug that kept Flyway disabled in this repository |
| 3 | `RequestIdFilter` — a request id in the MDC and in `X-Request-Id` on every response, so a 5xx in production can be tied to the request that caused it |
| 4 | `ErrorReporter` port with a logging implementation, called for every 5xx through the exception handler — the seam an error monitor plugs into |
| 5 | `MediaStorageHealthIndicator` — readiness fails when the upload directory is missing or read-only, which a database ping would never catch |
| 6 | 3 readiness tests: request-id echo, health components, diagnostics boundary |

The test suite is **111 tests, 0 failures, 0 errors**.

Two things this phase proved about the earlier work:

- The `@RestControllerAdvice` is loaded by every web slice, so a new constructor argument broke all
  eight slice tests at once. The reporter is now an `ObjectProvider`: the advice works with or
  without one, which is the honest design for an optional collaborator.
- The aggregate health endpoint is DOWN in this sandbox because Redis is absent. That is the correct
  answer, not a bug — the test now asserts the component this application owns (media storage)
  rather than the aggregate.

Still open, and worth naming plainly:

- **No error monitor is wired.** The seam exists; nothing pages anybody yet.
- **No load, accessibility or browser-matrix testing.** The UI was rendered at two widths, nothing more.
- **No backup automation or restore drill.** The runbook is written, the practice is not.
- **The admin surfaces are still the old static CMS**, not the modules the specification lists.

## Phase 8 (original estimate)

1. CI (`.github/workflows`): `mvn -B test` on push and PR; frontend typecheck + build.
2. Fix the 8 pre-existing `@WebMvcTest` slice errors so the suite is green and can gate merges.
3. Load and security testing, accessibility pass (WCAG AA), browser matrix, mobile.
4. Backups, restore drill, rollback runbook.

## Sequencing rules

- No billing before ownership is enforced and tested (spec §22).
- No template marketplace before the public portfolio engine renders one template correctly.
- The original portfolio design ships as template #1 before any second template is added.
