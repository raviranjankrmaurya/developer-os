#!/usr/bin/env bash
# Fails when two Flyway migrations share a version number.
#
# This is not hypothetical: V5 existed twice in this repository and Flyway refused to start at all,
# which is why the schema was being managed by Hibernate instead. Run this before any deploy.
set -euo pipefail

DIR="${1:-backend/src/main/resources/db/migration}"

if [ ! -d "$DIR" ]; then
  echo "migration directory not found: $DIR" >&2
  exit 1
fi

duplicates="$(ls "$DIR" | grep -E '^V[0-9]+__.*\.sql$' | sed -E 's/__.*//' | sort | uniq -d || true)"

if [ -n "$duplicates" ]; then
  echo "Duplicate Flyway versions found:" >&2
  echo "$duplicates" >&2
  exit 1
fi

count="$(ls "$DIR" | grep -cE '^V[0-9]+__.*\.sql$' || true)"
echo "migrations ok: $count files, no duplicate versions"
