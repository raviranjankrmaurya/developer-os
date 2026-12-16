# Environment Variables

Every variable below is read by the code in this repository. Values are placeholders — never commit
real credentials.

Legend: **R** required in production · **O** optional · **D** development only.

## Backend

| Variable | Need | Purpose |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | R | Must be `prod` in production. `prod` enables fail-fast security, Flyway, `ddl-auto=validate` and hides diagnostics |
| `SPRING_DATASOURCE_URL` | R | JDBC URL. Neon needs `?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME` | R | Database user |
| `SPRING_DATASOURCE_PASSWORD` | R | Database password |
| `JWT_SECRET` | R | Signing key. The app refuses to start with the public default outside the dev profile. Generate with `openssl rand -base64 48` |
| `APP_CORS_ALLOWED_ORIGINS` | R | Comma-separated exact origins. A wildcard is refused in the prod profile |
| `APP_PUBLIC_BASE_URL` | R | Frontend origin, used to build verification and reset links |
| `SPRING_DATA_REDIS_HOST` / `_PORT` / `_PASSWORD` | O | Cache. Without it the app runs on an in-process cache |
| `SPRING_DATA_REDIS_SSL_ENABLED` | O | `true` for Upstash and most managed Redis |
| `FLYWAY_ENABLED` | O | Defaults to `true` in prod |
| `FLYWAY_BASELINE_VERSION` | O | Defaults to `14`; the adoption point for a schema Hibernate created |
| `HIBERNATE_DDL_AUTO` | O | Defaults to `validate` in prod. `update` only while adopting an existing schema |
| `GEMINI_API_KEY` | O | AI Studio and the public assistant. Without it the AI endpoints answer 400 rather than inventing text |
| `APP_AI_DAILY_LIMIT` | O | AI requests per rolling 24 hours, default 20 |
| `APP_AI_COST_MICROS_PER_1K_CHARS` | O | Cost rate for the usage log. `0` means unknown, not free |
| `APP_BILLING_WEBHOOK_SECRET` | O | Required for any payment webhook to be accepted |
| `APP_BILLING_SANDBOX_CONFIRM` | D | Lets a sandbox checkout complete. Hard-disabled in `prod` |
| `APP_MEDIA_ROOT` | O | Upload directory. Single instance only |
| `ADMIN_BOOTSTRAP_USERNAME` / `_PASSWORD` / `_EMAIL` / `_RECOVERY_EMAIL` / `_MOBILE` | O | Creates the first operator account on an empty database. Remove the password afterwards |
| `GITHUB_API_TOKEN`, `GITHUB_USERNAME`, `LEETCODE_USERNAME`, `GFG_USERNAME` | O | Activity sync |
| `APP_AUTH_EXPOSE_TOKENS` | D | Returns verification and reset codes in API responses. Must stay `false` in production |
| `APP_DEV_TUNNEL_ENABLED` | D | The GET tunnel used by the old static frontend. Must stay `false` in production |

## Frontend (Netlify — build-time)

| Variable | Need | Purpose |
|---|---|---|
| `API_BASE` | R | Absolute backend URL for server-side fetches (portfolio metadata, sitemap, preview) |
| `NEXT_PUBLIC_API_BASE` | R | Absolute backend URL for browser calls |
| `NEXT_PUBLIC_SITE_URL` | R | Public origin; canonical URLs, Open Graph and the sitemap are built from it |

Changing a `NEXT_PUBLIC_*` value requires a redeploy — Next inlines it at build time.

## Secret hygiene

- The repository previously contained a real administrator password and a JWT signing key in
  `README.md` and `application.yml`. Both were removed, but **rotate `JWT_SECRET` and the operator
  password** if a deployment ever used those values: they remain in the public git history.
- Run `gitleaks detect` before making the repository public again.
