#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
ENVELOPE_SCHEMA="$ROOT/backend-contracts/src/main/resources/kafka/envelope.schema.json"
INTENT_SCHEMA="$ROOT/backend-contracts/src/main/resources/kafka/execution-intent.payload.schema.json"
RESULT_SCHEMA="$ROOT/backend-contracts/src/main/resources/kafka/execution-result.payload.schema.json"

required_envelope=(schema_version message_type produced_at ttl_ms signature kid payload)
required_intent=(execution_id attempt_no attempt_fence org_id project_id task_type)
required_result=(execution_id attempt_no attempt_fence state runner_id)

for key in "${required_envelope[@]}"; do
  if ! rg -q "\"$key\"" "$ENVELOPE_SCHEMA"; then
    echo "Kafka schema check failed: missing envelope field $key"
    exit 1
  fi
done

for key in "${required_intent[@]}"; do
  if ! rg -q "\"$key\"" "$INTENT_SCHEMA"; then
    echo "Kafka schema check failed: missing intent payload field $key"
    exit 1
  fi
done

for key in "${required_result[@]}"; do
  if ! rg -q "\"$key\"" "$RESULT_SCHEMA"; then
    echo "Kafka schema check failed: missing result payload field $key"
    exit 1
  fi
done

for enum_value in EXEC_INTENT EXEC_RESULT SECURITY_EVENT; do
  if ! rg -q "\"$enum_value\"" "$ENVELOPE_SCHEMA"; then
    echo "Kafka schema check failed: envelope message_type enum missing $enum_value"
    exit 1
  fi
done

if git -C "$ROOT" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  BASE_REF="${BASE_REF:-origin/main}"
  for rel in \
    backend-contracts/src/main/resources/kafka/envelope.schema.json \
    backend-contracts/src/main/resources/kafka/execution-intent.payload.schema.json \
    backend-contracts/src/main/resources/kafka/execution-result.payload.schema.json; do
    TMP_BASE="$(mktemp)"
    trap 'rm -f "$TMP_BASE"' EXIT
    if git -C "$ROOT" show "$BASE_REF:$rel" >"$TMP_BASE" 2>/dev/null; then
      removed_required="$(diff -u "$TMP_BASE" "$ROOT/$rel" | rg '^-    "[a-z_]+",' || true)"
      if [[ -n "$removed_required" ]]; then
        echo "Kafka schema check failed: required-like fields removed in $rel against $BASE_REF"
        echo "$removed_required"
        exit 1
      fi
    fi
  done
fi

echo "Kafka schema contract check passed."
