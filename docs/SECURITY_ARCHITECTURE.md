# Security Architecture — Raviranjan.OS

Audited `main` @ `3a5a2ac`. Phase 1 changes are on `feature/phase1-security-baseline`.

## 1. Threat model in one paragraph

Today the platform has exactly one valuable account: the administrator. Whoever obtains it can
read recruiter inquiries (name, e-mail, message), edit or delete all public content, change
integrations, and read the AI configuration. Public visitors can write to the database through
contact submissions and AI queries. After the multi-user migration the blast radius changes: a
single-tenant compromise becomes a cross-tenant data breach, so isolation becomes the primary
control and the current admin hardening becomes table stakes rather than the whole story.

## 2. Findings (pre-Phase 1), by severity

| Sev | Finding | Location |
|---|---|---|
| Critical | Hardcoded master password: entering `Admin@123456` against a legacy/dummy hash re-hashed it and logged the caller in | `service/impl/AuthServiceImpl.java` (legacy-hash repair block) |
| Critical | Username alias `raviranjan` / `raviranjankr` resolved to the first administrator row, bypassing username matching | same, `login()` |
| Critical | An administrator account was **created on the fly** during login when those credentials were entered | same, `login()` |
| Critical | Administrator seeded at startup with the published password `Admin@123456`, and re-hashed if the stored hash did not look like bcrypt | `config/DatabaseSeeder.java` |
| High | Credential-recovery OTP accepted only for a personal e-mail/mobile hardcoded in source, and the OTP was written to `audit_logs` in clear text | `AuthServiceImpl` |
| High | Public JWT signing key: the default secret was only logged as an error, never refused, so a forged admin token worked | `security/JwtTokenProvider.java`, `application.yml` |
| High | CORS property name mismatch (`app.cors.allowed-origins` read, `app.security.cors.allowed-origins` configured) meant the default `*` was always active | `config/SecurityConfig.java` |
| High | `anyRequest().permitAll()` catch-all: any endpoint not explicitly listed was public, including future ones | same |
| High | `POST /api/activity/sync` publicly triggerable (unauthenticated outbound provider calls) | `PublicActivityController` |
| Medium | Authorization kill-switch `APP_SECURITY_ENFORCE_ADMIN_AUTH=false` in production code | `SecurityConfig` |
| Medium | CRM admin endpoints relied on path matching only, with no method-level authorization | `ContactInquiryController` |
| Medium | Personal e-mail and mobile hardcoded as entity defaults, DDL defaults and auth fallbacks | `AdminUser`, `DatabaseSeeder`, `AuthServiceImpl` |
| Medium | Suspended administrator silently reactivated on successful login | `AuthServiceImpl.login()` |
| Medium | Production database fallback: unreachable DB silently redirected the app to a local container | `config/DataSourceConfig.java` |
| Medium | `DataSourceConfig` reads `.env` / `config.env` from disk paths at runtime (`/workspace_env/...`) | same |
| Low | `/api` root status exposes database mode and table row counts publicly | `ProfileController` |
| Low | `/api/profile` returns `email` and `phone`; there is no visibility flag (deliberate for this personal site, must become per-user setting in Phase 3) | `dto/profile/ProfileDto.java` |
| Low | Personal phone/e-mail and an admin-gate hint present in public JS | `public/main_app.js` |

## 3. What Phase 1 changed

1. **Master password removed.** No literal password exists in the login path. Password verification
   is BCrypt-only, against the stored hash.
2. **No account creation or repair during login.** Login can only authenticate an existing,
   non-deleted account.
3. **No startup seeding of credentials.** The first administrator is created from
   `ADMIN_BOOTSTRAP_*` configuration and only when the administrator table is empty. Existing
   administrators are never rewritten (password, e-mail, mobile, active flag untouched).
4. **Credential recovery uses the stored identity.** The OTP flow compares against the
   administrator record; if the record has no recovery e-mail or mobile, the flow raises a clear
   configuration error instead of falling back to a personal address. The OTP is no longer
   written to the audit log.
5. **JWT fail-fast.** Outside the `dev` profile the application refuses to start when `JWT_SECRET`
   is empty or is the old public default. In `dev` an ephemeral random key is generated (tokens
   are invalidated on restart).
6. **CORS.** Reads the property that is actually configured (`app.security.cors.allowed-origins`,
   env `APP_CORS_ALLOWED_ORIGINS`). Wildcard is refused in the `prod` profile and logged as a
   warning elsewhere; no configured origin means no cross-origin access.
7. **Deny by default.** `anyRequest().authenticated()`; the public surface is an explicit list.
   `/api/activity/sync` is admin-only; `/api/v1/auth/me` and `/change-password` require a token.
8. **No kill-switch.** The authorization bypass flag is gone.
9. **Method-level authorization** added to CRM admin endpoints.
10. **Database fail-fast** outside `dev`; the local-container fallback is development-only.
11. **Suspended accounts stay suspended.**

## 3a. Findings fixed during Phase 2 (found while adding the second identity)

| Sev | Finding | Location |
|---|---|---|
| Critical | `JwtAuthenticationFilter` fell back to `loadPrimaryAdmin()` whenever the token subject did not resolve, and `CustomUserDetailsService.loadUserById` itself fell back to "the first non-deleted administrator". The moment a second identity type existed, **every portfolio owner's token would have authenticated as the platform operator** | `security/JwtAuthenticationFilter.java`, `security/CustomUserDetailsService.java` |
| Critical | `GET /api/__tunnel` replayed an arbitrary method and path through a servlet `forward`, which does not re-enter the security filter chain — an unauthenticated caller could invoke `DELETE /api/admin/projects/all`. The handler ran inside the JWT filter, before authorization was evaluated | `security/JwtAuthenticationFilter.java` |
| Medium | `UnauthorizedException` had no handler in `GlobalExceptionHandler`, so authentication failures were reported as HTTP 500 instead of 401 | `exception/GlobalExceptionHandler.java` |
| Medium | `GET /api/projects/{slug}` returned any project by slug with no status filter — drafts and archived projects were readable on the public route | `service/impl/ProjectServiceImpl.java` |

Fixes: token-to-identity resolution now happens in `PlatformUserDetailsService` with **no
fallbacks** — an unknown subject resolves to no identity; tokens carry a `typ` claim (`admin` /
`user`) and are only ever looked up in the matching table. The tunnel is disabled unless
`APP_DEV_TUNNEL_ENABLED=true`, requires an administrator, and refuses any target outside `/api/`.
`UnauthorizedException` maps to 401, foreign ownership to 404. The public slug route now requires
`PUBLISHED` and a null owner.

## 3c. Findings fixed during Phase 3A

| Sev | Finding | Location |
|---|---|---|
| High | Public list endpoints returned every row of `experiences`, `education`, `achievements`, `certifications` and `skills`, and the public profile was "the first profile row". Once owners could add content, one owner's private entries would have appeared on the public site, and the profile lookup would have become non-deterministic | `service/impl/CareerServiceImpl.java`, `ProfileServiceImpl.java`, `mapper/SkillMapper.java` |
| Medium | `skills.name` and `projects.slug` were globally unique, so a second owner could not add "Java" or reuse a slug | `V10__per_owner_uniqueness.sql` |

## 3b. What Phase 2 added

- Two identities, one token format: `typ` claim, separate principals (`UserPrincipal` for the
  operator, `AppUserPrincipal` for a portfolio owner), separate tables.
- Sessions: refresh tokens stored as SHA-256 hashes, rotated on every use, with replay detection
  that revokes the whole family. A password change or reset revokes every session.
- Lockout: 5 failed attempts → 15 minutes, reset on success.
- Password policy: 10 characters minimum plus a short blocklist of common passwords.
- Verification and reset tokens: 32 random bytes, stored hashed, single use, 24 h / 1 h expiry.
- No user enumeration on resend-verification or forgot-password.
- `OwnershipGuard` is the only place that answers "who is the caller" for user content; the
  owner id never comes from the request.

## 4. Required production configuration

| Variable | Required | Notes |
|---|---|---|
| `JWT_SECRET` | Yes (non-`dev`) | `openssl rand -base64 48` |
| `SPRING_PROFILES_ACTIVE` | Yes | `prod` in production |
| `SPRING_DATASOURCE_URL/_USERNAME/_PASSWORD` | Yes | No fallback in `prod` |
| `APP_CORS_ALLOWED_ORIGINS` | Yes | Explicit origins, never `*` |
| `ADMIN_BOOTSTRAP_PASSWORD` | First boot only | Omit afterwards |
| `SPRING_DATA_REDIS_*` | Yes | Cache and SSE |
| `APP_PUBLIC_BASE_URL` | Yes | Base URL used in verification and reset links |
| `APP_DEV_TUNNEL_ENABLED` | No | Leave unset/false — the tunnel bypasses the filter chain |
| `APP_AUTH_EXPOSE_TOKENS` | No | Never true in production |

Startup in `prod` fails when the datasource, the JWT secret or the CORS origin list is missing or
insecure.

## 3d. What Phase 4 added

- **Publishing is a snapshot, not a view of live rows.** A visitor can only ever read a stored
  publication, so an in-progress draft is unreachable by construction rather than by filtering.
- **Preview tokens** are short-lived (30 minutes) JWTs with a `typ=preview` claim, signed with the
  session key. The public preview endpoint checks that the token's subject is the owner of the
  requested username, so a leaked preview link is useless against another portfolio, and the
  response is `no-store` with `X-Robots-Tag: noindex`.
- **Unpublished means 404**, for the page and for the API, with `noindex` metadata so a previously
  published portfolio cannot linger in search results as an indexable page.
- **Templates consume the snapshot only.** A template component receives plain data; it cannot
  reach the database and cannot execute anything a user supplied.

## 3e. What Phase 5 added

- **No user-supplied code in templates.** The database stores a slug; `TemplateRegistry` (backend)
  and a fixed component map (frontend) must both recognise it. An unknown slug is a 400 on write
  and falls back to the reference design on read.
- **Uploads are validated by content, not by claim.** The declared `Content-Type` is ignored: the
  magic bytes must be PNG, JPEG or WebP, the file must decode as an image, and the cap is 5 MB.
  Storage keys are generated by the server (`userId/uuid.ext`) and resolved with a traversal guard.
- **Media is served from an opaque UUID** and is immutable-cached. Anyone with the URL can fetch
  it, which is the same trade-off every portfolio CDN makes; the URL is unguessable and reveals
  nothing beyond the image.
- **Deletion is owner-scoped**: another user's asset id is a 404, exactly like a missing one.

## 3f. What Phase 6 added

- **A payment is only ever applied by a verified webhook.** A frontend success redirect grants
  nothing; the transaction stays `PENDING` until the provider's signed callback arrives.
- **The webhook is the authentication.** `POST /api/public/billing/webhook/{provider}` is public by
  necessity, so the HMAC over the raw body is checked before any state changes, compared in constant
  time. An unsigned or badly signed call is a 400 and changes nothing.
- **Idempotency per payment event.** `transactions.provider_ref` is unique and a repeated
  `payment.captured` returns early, so a redelivered webhook cannot grant a second entitlement.
- **Entitlements are checked on the write, not in the UI.** `PUT /api/v1/me/template` returns 402
  for an unentitled paid template; the picker hiding the button is a convenience, not the control.
- **The sandbox confirmation endpoint is development-only.** It signs its own webhook, so it is
  disabled by default and hard-disabled in the `prod` profile.

## 3g. What Phase 7 added

- **The model cannot write content.** A draft is stored as `PENDING`; `accept` is the only path
  that writes a field, and it re-checks ownership of the target row first.
- **The model only sees the owner's own content.** The prompt is built from that user's profile and
  project rows, and nothing else — no cross-user context.
- **Per-owner quota** (20 per 24 hours) enforced before the provider is called, so a runaway loop
  cannot spend money.
- **No key, no drafting.** When the provider is not configured the endpoint answers with a clear
  400 rather than inventing text.

Two further fixes made in this phase, both found in the audit and now closed:

| Sev | Finding | Fix |
|---|---|---|
| Medium | `GET /api` published the database mode and row counts to anyone | Diagnostics are returned only outside the `prod` profile |
| Medium | "The primary administrator" was `findAll().findFirst()` — with more than one admin row the credential-recovery OTP could be checked against a different account on each call | Ordered by creation time, deterministically |

## 3h. What Phase 8 added

- **CI on every push and pull request**, including a secret scan. Before this, nothing ran the tests
  except a human.
- **A duplicate-migration gate.** `scripts/check-migrations.sh` runs in CI, because two V5 files once
  made Flyway refuse to start and the schema quietly moved to Hibernate DDL.
- **Request correlation.** Every response carries `X-Request-Id` and the same id is in the log line,
  so a user reporting "it broke" can hand over a value that finds the error.
- **One reporting seam for 5xx.** Every unexpected error passes through `ErrorReporter`; the default
  implementation logs, and an error monitor is another bean.
- **Storage readiness.** The health endpoint fails when uploads cannot be written, instead of
  reporting healthy while every image upload 500s.

## 4a. Known weakness introduced by the dashboard (Phase 3B)

The dashboard stores the access and refresh tokens in `localStorage`, because the API
authenticates with a Bearer header and sets no cookie. Any XSS on the dashboard therefore yields a
full session. The fix is a backend-issued httpOnly, `SameSite=Lax` session cookie with CSRF
protection for state-changing requests; until then, keep the dashboard free of untrusted HTML and
do not add third-party scripts to it.

## 5. Open security work (Phase 3+)

1. **Isolation exists for projects only.** Identity, the ownership guard and the cross-user tests
   are in place; the other content types still need their entities mapped and their CRUD scoped
   (Phase 3), and their `user_id` columns back-filled before they can be `NOT NULL`.
2. **Rate limiting** is in-process (`ConcurrentHashMap`) in `AuthServiceImpl`; it resets on
   restart and does not work across instances. Move to Redis.
3. **`/api/analytics/track`** is public by design (page views) but unthrottled; add rate limiting
   and payload validation.
4. **Contact form** has moderation and per-IP limits but no CAPTCHA; keep an eye on abuse cost.
5. **Secrets on disk:** `DataSourceConfig` still loads `config.env`/`.env` from disk. Keep only if
   a deployment target requires it; prefer environment variables.
6. **Public JS** still contains a personal phone/e-mail used by the contact-form heuristic; move
   that logic server-side when the dashboard is rebuilt.
7. **`/api` root status** should stop publishing row counts and database mode in production.
8. **No dependency scanning / secret scanning** in CI. Add Dependabot and gitleaks in Phase 8.

## 6. Verification status

Verified here: compilation, the full unit suite, and 8 new tests that assert (a) startup fails
with a blank or default JWT secret, (b) an unlisted path, the admin API, the sync trigger and the
old `Admin@123456` password all return 401 through the real Spring Security filter chain.

Not verified here: any behaviour requiring PostgreSQL, Redis, the browser, or the live Render
deployment.
