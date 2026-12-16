# Multi-user conversion — where it stands

The brief asks for the existing Raviranjan.OS application to become multi-user without changing its UI.
This file maps every requirement to reality: what already works, what is missing, and the order the
rest has to happen in. Nothing here is a claim of completion.

## Already multi-user, with tests

The backend is multi-tenant today. Ownership is resolved from the authenticated principal on every
request — no controller accepts a `userId` from the body.

| Area | Endpoints | Owner column | Test |
|---|---|---|---|
| Profile and social links | `/api/v1/me/profile` | `profiles.user_id` | `OwnedPortfolioIsolationTest` |
| Projects | `/api/v1/me/projects` | `projects.user_id` | `MultiUserIsolationTest` |
| Experience, education, skills, achievements, certifications | `/api/v1/me/{experiences,education,skills,achievements,certifications}` | each table | `OwnedPortfolioIsolationTest` |
| Articles, research, lab, contribution stories | `/api/v1/me/{articles,research,lab,stories}` | each table | `OwnedContentTypesTest` |
| Publishing, drafts, preview | `/api/v1/me/portfolio/*`, `/api/public/portfolios/{username}` | snapshot per user | `PortfolioPublishingTest` |
| Templates and entitlements | `/api/v1/me/template`, `/api/public/templates` | per user | `TemplateAndMediaTest`, `BillingTest` |
| Media | `/api/v1/me/media` | `media_assets.user_id` | `TemplateAndMediaTest` |
| AI Studio drafts | `/api/v1/me/ai/*` | `ai_suggestions.user_id` | `AiStudioTest` |
| Accounts | `/api/v1/account/*` | — | `EmailVerificationCodeTest` |

A foreign row answers **404**, never 403: the API does not confirm that somebody else's row exists.

`V17__attach_legacy_rows_to_owner.sql` attaches the pre-multi-user rows (`user_id IS NULL`) to the
earliest account, which is the original owner. Until that runs, the owner's dashboard shows zero
projects even though the rows exist — that is the most likely first complaint.

## Not multi-user yet

| Module | Blocker |
|---|---|
| **The legacy UI itself** | `frontend/public/admin_app.js` calls **43 distinct `/api/admin/**` endpoints**, which are single-tenant by construction. The UI can only become multi-user when those calls are rewired to `/api/v1/me/**` and the legacy shell uses the user login instead of the admin credential flow. This is the core of the brief and the largest remaining piece |
| CRM (leads, contacts, companies, deals) | `ContactInquiry` has no owner column and no CRUD beyond create + admin list |
| Notifications | `Notification` has no owner column |
| AI conversations | `AiQueryLog` has no owner column; only the suggestion drafts are scoped |
| Analytics | `AnalyticsEvent` has no owner column |
| DSA notes | `DsaNote` depends on `DsaProblem`, which is shared; the pair needs an owner or a curated model |
| Homepage builder, site settings | `HomepageSection`, `SiteSetting` are single-tenant by design |
| Platform administration | No admin UI over users, roles, plans or abuse reports; the operator account exists but manages nothing |

## The order the rest has to happen in

1. **Legacy UI rewiring** — one module at a time, each behind a working `/api/v1/me/*` endpoint:
   dashboard metrics → profile → projects → experience/education/skills → achievements/certifications
   → writing/research/lab/stories. The design system and markup stay untouched; only the fetch calls
   and the auth guard change.
2. **Owner columns** for notifications, AI logs, analytics and CRM, each with a migration that
   back-fills to the owner account the same way V17 does.
3. **Platform administration** — a separate surface, not a user page: list users, suspend, change
   role, see plan and usage. It must sit behind `ROLE_SUPER_ADMIN`, which the user JWT does not grant.
4. **CRM and AI workspace** as new modules inside the same shell.

## What "preserve the UI" means here, concretely

The dashboard markup, sidebar, navbar, cards, tokens and both themes stay as they are. The only
changes allowed inside it are:

- the fetch URLs (`/api/admin/x` → `/api/v1/me/x`),
- the auth guard (admin credential gate → user session),
- removing the Database and Redis pills, already done in `fix/remove-database-ui`.

Everything else — including the metric card layout — is out of scope for change.
