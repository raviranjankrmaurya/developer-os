# Production Audit — Developer.OS

Branch: `feature/production-hardening`. Audited against the code in `main` at `6cbb5fc`.
Every row below was read from the repository; nothing here is inferred from the brief.

Severity: **P0** broken or exploitable in production · **P1** serious, fix before users ·
**P2** real but contained · **P3** polish.

## 1. Fixed in this branch

| # | Sev | Problem | File / module | Root cause | Fix | Evidence |
|---|---|---|---|---|---|---|
| 1 | P1 | The marketing site was `noindex`; only portfolio pages opted back in, so the homepage, and every future public page, could never be indexed | `web/app/layout.tsx` | A global `robots: { index: false }` added when the app was dashboard-only | Root metadata is now indexable; private screens carry their own `noindex` layout | `web/app/{login,register,verify-email,checkout}/layout.tsx`; `/dashboard/*` also sends `X-Robots-Tag` from `netlify.toml` |
| 2 | P1 | The API sent no security headers at all: no HSTS, no `nosniff`, no frame restriction, no CSP, no referrer policy | `config/SecurityConfig.java` | Only authorization was configured; response hardening was never added | Spring Security headers: HSTS (1 year, subdomains), `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Permissions-Policy`, CSP `default-src 'none'` | `mvn compile`; header chain compiles against Spring Security 6.1 |
| 3 | P1 | The frontend sent no security headers either, and served HTML from cache | `web/netlify.toml` | No `[[headers]]` block existed | CSP, HSTS, `nosniff`, frame denial, referrer policy, permissions policy, `must-revalidate` on documents, `X-Robots-Tag` on `/dashboard/*` | `web/netlify.toml` |
| 4 | P2 | `config.env.example` did not list the variables the code actually reads (billing secret, media root, AI limits, Flyway controls, all three frontend variables) | `config.env.example` | The file predates phases 5–8 | Every variable the code reads is documented with required/optional/dev-only marking | this file + `docs/ENVIRONMENT_VARIABLES.md` |

## 2. Open — needs a decision or an account, not code

| # | Sev | Problem | Why it is not fixed here | What unblocks it |
|---|---|---|---|---|
| 5 | **P1** | Access and refresh tokens live in `localStorage` (`web/lib/api.ts`), so any XSS in the dashboard can exfiltrate a session | The API is on Render and the app on Netlify: cookies would be cross-site, requiring `SameSite=None; Secure`, a CSRF token scheme, and `credentials: 'include'` on every call. That is a coordinated change across both hosts and both codebases, and it cannot be verified from this sandbox (no browser against the live pair) | Decide the topology: (a) put the API on an `api.<domain>` subdomain of the same registrable domain as the app, then cookies work with `SameSite=Lax` and CSRF stays simple; or (b) keep two hosts and accept `SameSite=None` + a double-submit CSRF token. Both are a phase of work, not a patch |
| 6 | P1 | A production payment provider is not wired. Billing runs on the sandbox provider, which cannot take money | No provider account exists, and inventing one would be fake functionality | Create a Razorpay (or Stripe) account, then add one `PaymentProvider` bean and set `APP_BILLING_WEBHOOK_SECRET` |
| 7 | P1 | Flyway has never executed against a real database. Migrations V1–V15 are unverified SQL | No PostgreSQL server is reachable from this sandbox | Run the cutover in `docs/DEPLOYMENT_GUIDE.md` §4 against a disposable Neon branch, then against production |
| 8 | P2 | Media is stored on local disk (`FilesystemMediaStorage`), which a multi-instance or redeployed host loses | Requires an object-storage account | Add an S3/R2 implementation of `MediaStorage`; nothing above the interface changes |
| 9 | P2 | No frontend unit tests and no end-to-end test of the register → publish → unpublish journey | The sandbox cannot run a browser against the deployed pair; component testing needs a test runner added to `web/` | Add Vitest + Testing Library, then Playwright against a disposable environment |
| 10 | P3 | Public portfolio cache is per-process (`ConcurrentMapCacheManager`), so two instances can serve different snapshots briefly | Redis is configured but the cache manager is in-memory | Switch the cache manager to Redis once `SPRING_DATA_REDIS_*` is set |
| 11 | P3 | DSA notes, skills categories, site settings, homepage builder and CRM inquiries have no per-user surface | They are single-tenant admin concepts; making them per-user is a product decision | Decide which of them a user should own |

## 3. Verified already correct

These were checked rather than assumed, and need no change:

- Ownership is enforced from the authenticated principal everywhere; no controller accepts a `userId` from the body. Cross-user access is a 404, never a 403.
- Refresh tokens rotate, are stored hashed, and a replayed token revokes the whole family.
- Verification codes are six digits, hashed, expire in 24 hours, and burn after five wrong attempts.
- Publishing writes an immutable snapshot; drafts are unreachable on public routes; preview tokens are signed, short-lived and bound to one user.
- Public DTOs carry no password hash, token, billing or internal id.
- Every 5xx goes through one `ErrorReporter` seam with a request id; health reports media storage readiness.
- CI runs the backend suite, the frontend typecheck and build, and a secret scan.

## 4. Test evidence

| Check | Result |
|---|---|
| `mvn test` (backend) | see §5 |
| `tsc --noEmit` (frontend) | passes |
| `next build` | passes, 25 routes |

## 5. Not claimed

This branch does **not** make Developer.OS production ready. Items 5–9 above are the gap between
"a working multi-user product" and "safe to open to strangers", and none of them can be closed
without an account, a decision or an environment this sandbox does not have.
