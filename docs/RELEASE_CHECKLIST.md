# Release Checklist

Run every line before merging `feature/*` into `main`. Anything not ticked is a reason to stop.

## Before the pull request

- [ ] `bash scripts/check-migrations.sh` — no duplicate Flyway versions
- [ ] `cd backend && mvn -B verify` — full suite green
- [ ] `cd web && npx tsc --noEmit` — no type errors
- [ ] `cd web && npm run build` — production build succeeds
- [ ] No new secret in the diff (`git diff | grep -i "password\|secret\|token"` by eye)
- [ ] Every new endpoint is covered by an ownership test

## Before deploying the backend

- [ ] `SPRING_PROFILES_ACTIVE=prod` is set (the app runs with development security settings otherwise)
- [ ] `JWT_SECRET` is set and is not the repository default
- [ ] `APP_CORS_ALLOWED_ORIGINS` lists the real frontend origin, no wildcard
- [ ] Database backed up, or the migration rehearsed on a disposable branch
- [ ] `FLYWAY_ENABLED` / `HIBERNATE_DDL_AUTO` match the intended state for this deploy
- [ ] Health check after deploy: `/actuator/health` returns `UP`

## Before deploying the frontend

- [ ] `API_BASE`, `NEXT_PUBLIC_API_BASE`, `NEXT_PUBLIC_SITE_URL` set to production values
- [ ] Deploy with **Clear cache** — `NEXT_PUBLIC_*` values are inlined at build time
- [ ] `/` shows the landing page, not a redirect to login
- [ ] `/robots.txt` and `/sitemap.xml` answer 200

## Smoke test after deploy

- [ ] Register → verification code → login
- [ ] Dashboard loads; a CRUD write succeeds
- [ ] Publish a portfolio, open `/u/<username>` in a private window
- [ ] Unpublish, confirm the same URL is 404
- [ ] `curl -I` the API and confirm `Strict-Transport-Security` and `X-Content-Type-Options`

## Rollback

Backend: Render → Deploys → the previous successful deploy → **Redeploy**. The database is not
rolled back by that; a schema change needs its own reverse migration.

Frontend: Netlify → Deploys → the previous deploy → **Publish deploy**.

If a migration has already run and must be undone, restore the backup taken above. Never edit an
applied migration file.
