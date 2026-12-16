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

## 4. Required production configuration

| Variable | Required | Notes |
|---|---|---|
| `JWT_SECRET` | Yes (non-`dev`) | `openssl rand -base64 48` |
| `SPRING_PROFILES_ACTIVE` | Yes | `prod` in production |
| `SPRING_DATASOURCE_URL/_USERNAME/_PASSWORD` | Yes | No fallback in `prod` |
| `APP_CORS_ALLOWED_ORIGINS` | Yes | Explicit origins, never `*` |
| `ADMIN_BOOTSTRAP_PASSWORD` | First boot only | Omit afterwards |
| `SPRING_DATA_REDIS_*` | Yes | Cache and SSE |

Startup in `prod` fails when the datasource, the JWT secret or the CORS origin list is missing or
insecure.

## 5. Open security work (Phase 2+)

1. **Isolation is not implemented.** There is nothing to isolate yet. Phase 2 must add ownership,
   a server-side ownership guard and the ten specified cross-user tests.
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
