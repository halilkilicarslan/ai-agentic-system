#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
SCHEMA_REL="backend-contracts/src/main/resources/graphql/schema.graphqls"
SCHEMA="$ROOT/$SCHEMA_REL"

if ! rg -q '^type Mutation' "$SCHEMA"; then
  echo "GraphQL gate failed: Mutation type missing"
  exit 1
fi

if ! rg -q '^type Query' "$SCHEMA"; then
  echo "GraphQL gate failed: Query type missing"
  exit 1
fi

if ! rg -q '^type ProviderPolicy' "$SCHEMA"; then
  echo "GraphQL gate failed: ProviderPolicy type missing"
  exit 1
fi

if ! rg -q 'providerPolicies: \[ProviderPolicy!\]!' "$SCHEMA"; then
  echo "GraphQL gate failed: providerPolicies query missing"
  exit 1
fi

if ! rg -q '^type Team' "$SCHEMA"; then
  echo "GraphQL gate failed: Team type missing"
  exit 1
fi

if ! rg -q '^type Agent' "$SCHEMA"; then
  echo "GraphQL gate failed: Agent type missing"
  exit 1
fi

if ! rg -q '^type Task' "$SCHEMA"; then
  echo "GraphQL gate failed: Task type missing"
  exit 1
fi

if ! rg -q 'createTask\(input: CreateTaskInput!\): Task!' "$SCHEMA"; then
  echo "GraphQL gate failed: createTask mutation missing"
  exit 1
fi

if ! rg -q '^type Subscription' "$SCHEMA"; then
  echo "GraphQL gate failed: Subscription type missing"
  exit 1
fi

if ! rg -q 'taskEvents\(taskId: ID!\): TaskEvent!' "$SCHEMA"; then
  echo "GraphQL gate failed: taskEvents subscription missing"
  exit 1
fi

if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  BASE_REF="${BASE_REF:-origin/main}"
  TMP_BASE="$(mktemp)"
  trap 'rm -f "$TMP_BASE"' EXIT

  if git -C "$ROOT" show "$BASE_REF:$SCHEMA_REL" >"$TMP_BASE" 2>/dev/null; then
    removed_fields="$(diff -u "$TMP_BASE" "$SCHEMA" | rg '^-  [A-Za-z_][A-Za-z0-9_]*\s*:' || true)"
    if [[ -n "$removed_fields" ]]; then
      echo "GraphQL gate failed: field removals detected against $BASE_REF"
      echo "$removed_fields"
      exit 1
    fi
  fi
fi

echo "GraphQL schema gate passed."
