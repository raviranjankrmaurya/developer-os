# Implementation Plan — Raviranjan.OS → multi-user SaaS

Phase 0 deliverable. No code was changed to produce this file.
Order is deliberate: **security and ownership before features, billing last.**

## Phase 0 — Audit (this branch)

- [x] Read the repository: 21 controllers, 42 entities, 18 admin endpoints, 2 static frontends, 8 migrations
- [x] Record blocking defects — duplicate `V5`, default JWT secret, default DB password, wildcard CORS, no user model
- [x] Write `docs/PRODUCT_ARCHITECTURE.md` and this plan
- [ ] Owner sign-off on the decisions in §4 of the architecture document

**Exit criteria:** the two documents exist and the blocker list is agreed.

## Phase 1 — Foundation: fix what blocks everything

1. Resolve the duplicate migration: renumber `V5__enhanced_notifications_and_events.sql` to `V6` and
   shift the two seeds that follow. Never edit an applied migration's contents.
2. Remove the committed defaults: `JWT_SECRET` and `SPRING_DATASOURCE_PASSWORD` must fail fast when
   missing in the `prod` profile instead of falling back to a published value.
3. CORS: no wildcard outside the dev profile; an explicit origin list from `APP_CORS_ALLOWED_ORIGINS`.
4. Security headers: HSTS, `nosniff`, frame denial, referrer and permissions policy.
5. A `prod` profile that refuses to start with development defaults.

**Exit criteria:** the app starts against a clean database with Flyway owning the schema, and refuses
to start with an insecure configuration.

## Phase 2 — Users and ownership

1. `users` entity: email, username, password hash, verified flag, role, timestamps.
2. Registration, email verification (six-digit code, expiring, attempt-capped), login, refresh-token
   rotation, logout, password reset.
3. `user_id` on every content table — profile, projects, experience, education, skills, achievements,
   certifications, articles, research, lab, contribution stories, and the CRM rows.
4. A backfill migration that attaches every existing row to the original owner account, so nothing is
   lost and the owner's dashboard is not empty.
5. Service-layer ownership resolution; a foreign row is a 404.
6. Cross-user tests with two accounts and an operator.

**Exit criteria:** two users, each with their own rows; a test proves neither can read, edit or delete
the other's.

## Phase 3 — User dashboard

1. Add `/api/v1/me/**` endpoints mirroring the 18 admin ones, scoped by owner.
2. Rewire `admin_app.js` module by module — dashboard, profile, projects, experience, education,
   skills, achievements, certifications, writing, research, lab, stories. Markup unchanged.
3. Replace the single admin credential gate with the user session.
4. Remove the Database and Redis pills from the user-facing panel (infrastructure is not a product
   control).

**Exit criteria:** a new user signs up and manages their own content in the existing UI, with no
trace of anyone else's.

## Phase 4 — Public portfolios and templates

1. `/u/{username}` resolves the owner and renders their published snapshot.
2. Publishing writes a snapshot; drafts stay private; unpublish removes the page.
3. The current public site becomes template `reference`; add a second template to prove the contract.
4. Settings → Templates switches presentation only; content never moves.
5. Per-portfolio metadata, sitemap of published portfolios only.

**Exit criteria:** two users publish two portfolios that render independently, and unpublishing one
leaves the other untouched.

## Phase 5 — Platform administration

1. `ROLE_SUPER_ADMIN`, separate from any portfolio account.
2. `/super-admin`: users, status, role, plan, usage, abuse reports.
3. Audit log of operator actions.

**Exit criteria:** an ordinary user hitting `/super-admin` gets 403, and the operator can suspend an
account without touching its data.

## Phase 6 — Hardening

Rate limits on login, registration, verification and public AI; upload validation; CSP review; log
hygiene (no tokens, no passwords); error responses that do not leak internals.

**Exit criteria:** abuse limits verified by tests, not by configuration alone.

## Phase 7 — Billing and marketplace

Plans, one-time template purchases, subscription entitlements with expiry, webhook signature
verification, idempotent event handling. **Only after** ownership and publishing are correct, and only
once a payment provider account exists.

## Phase 8 — AI workspace and CRM

Per-user AI conversations with quotas and cost tracking; CRM records scoped to their account. Both
inside the existing shell, not as new applications.

## Risks

| Risk | Mitigation |
|---|---|
| Rewiring 18 endpoints into the legacy panel breaks modules silently | One module per commit, each with a test and a screenshot |
| Backfill attaches the wrong rows to the wrong account | Only rows with `user_id IS NULL` are touched; the migration is re-runnable and logged |
| Template abstraction leaks content assumptions | Second template built early, in Phase 4, to force the contract |
| Billing built before ownership | Deliberately last |

## What this plan does not promise

Dates. Each phase ends with evidence — tests, a build, a rendered screen — and the next phase does
not start until that evidence exists.
