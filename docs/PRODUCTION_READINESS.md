# Production Readiness

Status of every item that decides whether Developer.OS can be opened to strangers. Labels:
**READY**, **PENDING** (implemented, not verified in production), **BLOCKED** (needs the owner).

| Area | Status | Evidence / blocker |
|---|---|---|
| Public marketing site | **READY** | Six pages live, verified in production |
| Sitemap and robots | **PENDING** | Fixed and tested on a branch; needs a Netlify deploy to be live |
| Portfolio publishing, drafts, unpublish | **READY** | 119 backend tests; publishing writes an immutable snapshot |
| Multi-user isolation | **READY** | Isolation suites for every content type; foreign row = 404 |
| Email verification (six-digit code) | **READY** | Code flow with a five-attempt cap |
| Session security | **BLOCKED** | Tokens live in `localStorage`. Cookies need `api.<domain>` and a CSRF scheme |
| Security headers | **READY** | HSTS, nosniff, frame denial, referrer, permissions, CSP |
| Database migrations | **BLOCKED** | Flyway has never run against a real database |
| Payments | **BLOCKED** | Sandbox provider only; needs a Razorpay/Stripe account |
| Media storage | **BLOCKED** | Local disk; needs R2/S3 for more than one instance |
| Redis cache | **PENDING** | In-process cache today; Redis configured but not used by the cache manager |
| Email delivery (SPF/DKIM/DMARC) | **BLOCKED** | No mail provider and no domain |
| Frontend unit tests | **READY** | `node --test`, six URL-resolution tests |
| Browser end-to-end tests | **BLOCKED** | Needs Playwright plus a disposable environment |
| CI | **READY** | Backend suite, frontend tests, typecheck, build, secret scan |

Nothing here is called production ready without the evidence column pointing at something that ran.
