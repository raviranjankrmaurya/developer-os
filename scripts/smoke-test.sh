#!/usr/bin/env bash
# End-to-end smoke test: register → verify → login → create a project → publish →
# read the public portfolio → unpublish → confirm it is gone.
#
# Usage: BASE_URL=http://localhost:8080 bash scripts/smoke-test.sh
# Needs curl and jq. The verification code is only returned when the API runs with
# APP_AUTH_EXPOSE_TOKENS=true, which is a development-only switch.
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
USERNAME="smoke$(date +%s)"
EMAIL="${USERNAME}@example.com"
PASSWORD="CorrectHorse9"
pass=0
fail=0

check() { # name expected actual
  if [ "$2" = "$3" ]; then echo "  PASS  $1 ($3)"; pass=$((pass + 1));
  else echo "  FAIL  $1 (expected $2, got $3)"; fail=$((fail + 1)); fi
}

echo "Smoke test against ${BASE_URL} as ${USERNAME}"

status=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE_URL/api/v1/account/register" \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"username\":\"$USERNAME\",\"password\":\"$PASSWORD\"}")
check "register" 201 "$status"

code=$(curl -s -X POST "$BASE_URL/api/v1/account/resend-verification" \
  -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\"}" | jq -r '.data.code // empty')
if [ -z "$code" ]; then
  echo "  SKIP  verification — the API is not exposing the code (set APP_AUTH_EXPOSE_TOKENS=true)"
else
  status=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE_URL/api/v1/account/verify-email-code" \
    -H 'Content-Type: application/json' -d "{\"email\":\"$EMAIL\",\"code\":\"$code\"}")
  check "verify email" 200 "$status"
fi

token=$(curl -s -X POST "$BASE_URL/api/v1/account/login" -H 'Content-Type: application/json' \
  -d "{\"identifier\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | jq -r '.data.accessToken')
[ -n "$token" ] && [ "$token" != "null" ] && check "login" "token" "token" || check "login" "token" "none"
auth="Authorization: Bearer $token"

created=$(curl -s -X POST "$BASE_URL/api/v1/me/projects" -H "$auth" -H 'Content-Type: application/json' \
  -d '{"title":"Smoke test project","shortSummary":"Created by scripts/smoke-test.sh","fullDescription":"Proves the create, publish and unpublish path works end to end.","status":"PUBLISHED","featured":true}')
check "create project" "true" "$(echo "$created" | jq -r '.success')"

total=$(curl -s "$BASE_URL/api/v1/me/projects" -H "$auth" | jq -r '.data.totalElements')
check "project is listed" 1 "$total"

curl -s -X POST "$BASE_URL/api/v1/me/portfolio/publish" -H "$auth" >/dev/null
status=$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/api/public/portfolios/$USERNAME")
check "public portfolio" 200 "$status"

projects=$(curl -s "$BASE_URL/api/public/portfolios/$USERNAME" | jq -r '.data.projects | length')
check "published snapshot carries the project" 1 "$projects"

curl -s -X POST "$BASE_URL/api/v1/me/portfolio/unpublish" -H "$auth" >/dev/null
status=$(curl -s -o /dev/null -w '%{http_code}' "$BASE_URL/api/public/portfolios/$USERNAME")
check "unpublish removes the page" 404 "$status"

echo
echo "passed: $pass   failed: $fail"
[ "$fail" -eq 0 ]
