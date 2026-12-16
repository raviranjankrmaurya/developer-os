# web/ — Raviranjan.OS dashboard

Next.js (App Router) + TypeScript dashboard for portfolio owners. It talks to the Spring Boot API
in `../backend` and replaces nothing: `../frontend` is still the deployed public site, so the
cutover is a deliberate step, not a side effect of this folder existing.

## Run it

```bash
npm install
npm run dev                      # http://localhost:3000, proxies nothing by default
```

The dashboard calls `/api/...` on its own origin. Two ways to reach the backend:

1. **Development:** run the backend on `:8080` and start with a proxy target.

   ```bash
   API_PROXY_TARGET=http://localhost:8080 npm run dev
   ```

   `next dev` reads `next.config.mjs` on start, so the variable takes effect immediately.

2. **Production on Netlify:** `web/netlify.toml` is already there — it sets the base directory,
   the build command and the `@netlify/plugin-nextjs` runtime that App Router needs. Set
   `NEXT_PUBLIC_API_BASE` to the backend's absolute URL so the browser calls it directly (and add
   the Netlify origin to `APP_CORS_ALLOWED_ORIGINS` on the backend). If you would rather keep the
   calls same-origin, uncomment the `[[redirects]]` block in `netlify.toml` instead.

`next build` bakes the rewrite into the route manifest, so for a local production-mode run set the
variable **at build time**:

```bash
API_PROXY_TARGET=http://localhost:8080 npm run build && npx next start
```

## Screens

| Route | Purpose |
|---|---|
| `/` | Landing: what the product is, with the honest "publishing arrives later" note |
| `/login`, `/register`, `/verify-email` | Account lifecycle against `/api/v1/account` |
| `/dashboard` | Overview: real counts from the API, profile completion computed from your own data |
| `/dashboard/profile` | Identity fields and social links (saved together) |
| `/dashboard/projects` | Draft projects, owner-scoped |
| `/dashboard/experience`, `/education`, `/skills`, `/achievements`, `/certifications` | List editors |

The five list screens are one component (`components/ListEditor.tsx`) driven by a field schema, so
adding a section is a data change rather than another 200 lines of form code.

## Known limitations

1. **Tokens live in `localStorage`.** The API authenticates with a Bearer header and sets no
   cookie, so a session has to be held somewhere the JavaScript can read. That is XSS-exposed.
   The durable fix is an httpOnly session cookie issued by the backend, tracked in
   `docs/SECURITY_ARCHITECTURE.md`.
2. **Fonts are linked, not bundled.** `app/layout.tsx` links Inter and JetBrains Mono from Google
   Fonts so a build never depends on a network fetch; if the request fails the system stack takes
   over. Self-hosting the two families is the better end state.
3. **No publish action.** Projects are drafts by design until the public portfolio engine exists.
   The top bar says so rather than showing a disabled button.
4. **No light theme in this app yet.** The tokens in `app/globals.css` are the dark palette; the
   static site's `design-system.css` already carries a `html.light` set to port.
