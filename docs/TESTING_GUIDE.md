# Testing Guide

## What exists

| Layer | Command | What it covers |
|---|---|---|
| Backend suite | `cd backend && mvn -B test` | 119 tests: unit, `@WebMvcTest` slices, and full `@SpringBootTest` integration tests on H2 in PostgreSQL mode |
| Migration check | `bash scripts/check-migrations.sh` | duplicate Flyway versions |
| Frontend types | `cd web && npx tsc --noEmit` | the whole TypeScript surface |
| Frontend build | `cd web && npm run build` | every route compiles and prerenders |
| CI | `.github/workflows/ci.yml` | all of the above, plus a gitleaks secret scan |

## The tests that matter most

- **Isolation** — `MultiUserIsolationTest`, `OwnedPortfolioIsolationTest`, `OwnedContentTypesTest`:
  user A cannot read, edit, delete or publish user B's rows, and a foreign row is a 404.
- **Publishing** — `PortfolioPublishingTest`: publish, unpublish, draft privacy, snapshot
  immutability, preview token binding.
- **Billing** — `BillingTest`: webhook signature, idempotency, permanent purchase vs expiring
  subscription, cross-user entitlement.
- **Verification** — `EmailVerificationCodeTest`: code verification, wrong-code cap, burned token.
- **Security baseline** — `SecurityBaselineIntegrationTest`: deny-by-default, 401s, no master password.

## Running against a real database

The suite uses H2, so it proves behaviour, not PostgreSQL compatibility. Before a release, run the
migrations on a disposable Neon branch:

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://<branch-host>/<db>?sslmode=require'
export SPRING_DATASOURCE_USERNAME=... SPRING_DATASOURCE_PASSWORD=...
export SPRING_PROFILES_ACTIVE=prod FLYWAY_ENABLED=true HIBERNATE_DDL_AUTO=validate
cd backend && mvn -B spring-boot:run
```

Watch for `Successfully applied N migrations`, then `The following 1 profile is active: "prod"`.

## Not implemented

- No frontend unit or component tests, and no Playwright end-to-end suite. Both need a test runner
  added to `web/` and a browser against a running environment; neither exists here. This is listed
  as an open item in `docs/PRODUCTION_AUDIT.md`.
