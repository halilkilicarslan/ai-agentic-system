#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MIGRATIONS_DIR="$ROOT/backend-adapters/src/main/resources/db/migration"

failures=0

for file in "$MIGRATIONS_DIR"/*.sql; do
  [[ -f "$file" ]] || continue

  if rg -q 'DROP TABLE|TRUNCATE TABLE' "$file"; then
    echo "[FAIL] $file: destructive DDL detected (DROP/TRUNCATE TABLE)"
    failures=$((failures + 1))
  fi

  if rg -q 'DROP POLICY|CREATE POLICY' "$file" && ! rg -q 'BEGIN|begin' "$file"; then
    echo "[FAIL] $file: policy swap detected without explicit transaction block"
    failures=$((failures + 1))
  fi

  if rg -q 'DROP POLICY|CREATE POLICY' "$file" && ! rg -q 'COMMIT|commit' "$file"; then
    echo "[FAIL] $file: policy swap detected without explicit COMMIT"
    failures=$((failures + 1))
  fi

  if rg -q 'DISABLE ROW LEVEL SECURITY' "$file"; then
    echo "[FAIL] $file: disabling RLS is not allowed"
    failures=$((failures + 1))
  fi

  if rg -q 'CREATE INDEX' "$file" && ! rg -q 'CONCURRENTLY' "$file" && ! rg -q 'lint:allow-nonconcurrent-index' "$file"; then
    echo "[FAIL] $file: CREATE INDEX without CONCURRENTLY (or explicit lint override)"
    failures=$((failures + 1))
  fi

  if rg -q 'DROP POLICY|CREATE POLICY' "$file" && ! rg -q 'SECURITY_REVIEW_REQUIRED' "$file"; then
    echo "[WARN] $file: policy change detected without SECURITY_REVIEW_REQUIRED tag"
  fi
done

if [[ $failures -gt 0 ]]; then
  echo "Migration lint failed with $failures issue(s)."
  exit 1
fi

echo "Migration lint passed."
