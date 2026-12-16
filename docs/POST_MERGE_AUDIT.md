# Post-Merge Audit — main @ `9389080`

Audited after PR #1 merged. Everything below was checked against the deployed site and the code,
not inferred.

## Verified in production

| Check | Result |
|---|---|
| `/` serves the merged marketing landing page | **PASS** — the live HTML contains "Your developer identity, beautifully built", the six-step journey and the `web v0.4.0` build stamp |
| `/features`, `/templates`, `/pricing`, `/about`, `/faq`, `/contact` | **PASS** — all render with unique titles and canonicals |
| `robots.txt` | **PASS** — public pages allowed, dashboard/auth/checkout disallowed |
| Security headers on the API | Present since the hardening branch (HSTS, nosniff, frame denial, CSP) |

The "old Private Beta content on `/`" report did not reproduce: the live document is the new
landing page. That symptom is a cached document in the reporter's browser — the fix for it is the
`Cache-Control: must-revalidate` header already in `netlify.toml`, plus a hard reload.

## Confirmed defect — sitemap and robots URLs

| Field | Production value (before) | Expected |
|---|---|---|
| Homepage `<loc>` | *empty* | `https://developero.netlify.app` |
| Other `<loc>` | `/features` (relative) | `https://developero.netlify.app/features` |
| `robots.txt` sitemap line | `Sitemap: /sitemap.xml` | absolute URL |

**Root cause.** `web/lib/portfolio.ts` read the origin as:

```ts
export const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL ?? 'http://localhost:3000';
```

The Netlify variable exists but is empty. `??` only falls back for `null`/`undefined`, so an empty
string passed straight through and every `${SITE_URL}${path}` became a relative URL. The homepage
entry interpolated to nothing at all.

**Fix.** `web/lib/site-url.mjs` resolves the origin with validation:

- empty or whitespace → documented production fallback
- malformed or non-HTTP(S) → fallback
- `localhost`, `127.0.0.1`, `::1`, `*.local` → fallback **in a production build**, honoured in development
- a valid origin is normalised to `protocol//host`, dropping any path or trailing slash

`absoluteUrl()` then joins every path, so a relative entry is impossible by construction. The
sitemap also tolerates a failing API: the public pages are still listed when the portfolio list
cannot be fetched.

## Test evidence

```
$ npm test            # node --test tests/
# tests 6  # pass 6  # fail 0
```

Six tests cover: unset value, empty string (the actual bug), localhost in production vs development,
trailing slash and path stripping, malformed values, and absolute URL joining.

End-to-end check with the production condition reproduced — `NEXT_PUBLIC_SITE_URL="" npm run build`,
then `next start`:

```
<loc>https://developero.netlify.app</loc>
<loc>https://developero.netlify.app/features</loc>
...
Sitemap: https://developero.netlify.app/sitemap.xml
```

Seven absolute `<loc>` entries, no relative ones, no empty one.

## Still open

See `docs/PRODUCTION_READINESS.md` — the blockers are unchanged: cookie-based sessions, a real
payment provider, the first Flyway run, object storage, and browser end-to-end tests.
