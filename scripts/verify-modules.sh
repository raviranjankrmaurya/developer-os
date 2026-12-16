#!/usr/bin/env bash
# Checks that every owner-scoped module answers, that a write works in each content
# type, that publishing and unpublishing behave, and that a second account sees none
# of the first account's rows.
#
# Usage: BASE_URL=http://localhost:8080 bash scripts/verify-modules.sh
# Needs curl and jq, and APP_AUTH_EXPOSE_TOKENS=true so the verification code is readable.
set -uo pipefail
B="${BASE_URL:-http://127.0.0.1:8095}"
U="verify$(date +%s)"; E="$U@example.com"; P="CorrectHorse9"
pass=0; fail=0
ok()   { echo "  PASS  $1"; pass=$((pass+1)); }
bad()  { echo "  FAIL  $1  ($2)"; fail=$((fail+1)); }
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

code -X POST "$B/api/v1/account/register" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$E\",\"username\":\"$U\",\"password\":\"$P\"}" | grep -q 201 && ok "register" || bad "register" "$?"
C=$(curl -s -X POST "$B/api/v1/account/resend-verification" -H 'Content-Type: application/json' -d "{\"email\":\"$E\"}" | jq -r '.data.code // empty')
[ "$(code -X POST "$B/api/v1/account/verify-email-code" -H 'Content-Type: application/json' -d "{\"email\":\"$E\",\"code\":\"$C\"}")" = "200" ] && ok "verify email" || bad "verify email" ""
T=$(curl -s -X POST "$B/api/v1/account/login" -H 'Content-Type: application/json' -d "{\"identifier\":\"$E\",\"password\":\"$P\"}" | jq -r '.data.accessToken')
A="Authorization: Bearer $T"
[ -n "$T" ] && [ "$T" != null ] && ok "login" || bad "login" ""

# every owner-scoped collection must answer 200 for a brand-new account
for ep in profile projects experiences education skills achievements certifications articles research lab stories billing portfolio/status; do
  s=$(code "$B/api/v1/me/$ep" -H "$A")
  [ "$s" = "200" ] && ok "GET /$ep" || bad "GET /$ep" "$s"
done

# one write per module that has a known payload
mk() { # name path json
  s=$(curl -s -X POST "$B/api/v1/me/$2" -H "$A" -H 'Content-Type: application/json' -d "$3" | jq -r '.success // false')
  [ "$s" = "true" ] && ok "POST /$2" || bad "POST /$2" "rejected"
}
mk project  projects  '{"title":"Verify project","shortSummary":"summary","fullDescription":"description","status":"PUBLISHED","featured":true}'
mk article  articles  '{"title":"Verify article","content":"Body of the article"}'
mk research research  '{"title":"Verify paper","abstractText":"Abstract text","authors":"R. Kumar"}'
mk lab      lab       '{"title":"Verify experiment","objective":"Objective","description":"Description"}'
mk story    stories   '{"title":"Verify story","repository":"org/repo","problem":"Problem","whatIContributed":"Patch"}'

curl -s -X POST "$B/api/v1/me/portfolio/publish" -H "$A" >/dev/null
[ "$(code "$B/api/public/portfolios/$U")" = "200" ] && ok "publish → public page" || bad "publish → public page" ""
curl -s -X POST "$B/api/v1/me/portfolio/unpublish" -H "$A" >/dev/null
[ "$(code "$B/api/public/portfolios/$U")" = "404" ] && ok "unpublish → 404" || bad "unpublish → 404" ""

# a second account must not see the first one's rows
U2="other$(date +%s)"; E2="$U2@example.com"
curl -s -X POST "$B/api/v1/account/register" -H 'Content-Type: application/json' -d "{\"email\":\"$E2\",\"username\":\"$U2\",\"password\":\"$P\"}" >/dev/null
C2=$(curl -s -X POST "$B/api/v1/account/resend-verification" -H 'Content-Type: application/json' -d "{\"email\":\"$E2\"}" | jq -r '.data.code // empty')
curl -s -X POST "$B/api/v1/account/verify-email-code" -H 'Content-Type: application/json' -d "{\"email\":\"$E2\",\"code\":\"$C2\"}" >/dev/null
T2=$(curl -s -X POST "$B/api/v1/account/login" -H 'Content-Type: application/json' -d "{\"identifier\":\"$E2\",\"password\":\"$P\"}" | jq -r '.data.accessToken')
n2=$(curl -s "$B/api/v1/me/projects" -H "Authorization: Bearer $T2" | jq -r '.data.totalElements')
[ "$n2" = "0" ] && ok "user B sees none of user A's projects" || bad "isolation" "$n2 rows"
[ "$(code "$B/api/v1/me/projects")" = "401" ] && ok "anonymous request rejected" || bad "anonymous request" ""

echo; echo "passed: $pass   failed: $fail"
[ "$fail" -eq 0 ]
