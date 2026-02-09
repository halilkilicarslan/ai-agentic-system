#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DOCS_DIR="$ROOT/docs"
BOARD="$DOCS_DIR/status-board.md"
README_FILE="$DOCS_DIR/README.md"

fail() {
  echo "Validation failed: $1" >&2
  exit 1
}

frontmatter_value() {
  local key="$1"
  local file="$2"

  awk -v key="$key" '
    NR == 1 && $0 == "---" { in_fm = 1; next }
    in_fm && $0 == "---" { exit }
    in_fm {
      if (index($0, key ":") == 1) {
        print substr($0, length(key) + 3)
        exit
      }
    }
  ' "$file"
}

is_allowed_status() {
  case "$1" in
    active|needs-review|deprecated|superseded) return 0 ;;
    *) return 1 ;;
  esac
}

is_allowed_owner() {
  case "$1" in
    platform-team|security-team|sre-team|finance-ops-team|product-team) return 0 ;;
    *) return 1 ;;
  esac
}

DOC_FILES=()
while IFS= read -r line; do
  DOC_FILES+=("$line")
done < <(find "$DOCS_DIR" -maxdepth 1 -type f -name '*-v[0-9].[0-9].md' -print | sort)

[[ ${#DOC_FILES[@]} -gt 0 ]] || fail "no semver versioned docs found"

[[ -f "$README_FILE" ]] || fail "missing $README_FILE"
[[ -f "$BOARD" ]] || fail "missing $BOARD"

total_open=0
total_done=0
total_items=0
total_with_acceptance=0
total_without_acceptance=0

declare -a missing_acceptance

for file in "${DOC_FILES[@]}"; do
  base="$(basename "$file")"

  first_line="$(sed -n '1p' "$file")"
  [[ "$first_line" == "---" ]] || fail "$base missing frontmatter start delimiter"

  if ! awk 'NR > 1 && $0 == "---" { found = 1; exit } END { exit(found ? 0 : 1) }' "$file"; then
    fail "$base missing frontmatter end delimiter"
  fi

  for key in doc_id version status owner last_reviewed source_of_truth; do
    value="$(frontmatter_value "$key" "$file")"
    [[ -n "$value" ]] || fail "$base missing required frontmatter key: $key"
  done

  doc_id="$(frontmatter_value doc_id "$file")"
  version="$(frontmatter_value version "$file")"
  status="$(frontmatter_value status "$file")"
  owner="$(frontmatter_value owner "$file")"
  last_reviewed="$(frontmatter_value last_reviewed "$file")"
  source_of_truth="$(frontmatter_value source_of_truth "$file")"

  expected_doc_id="$(echo "$base" | sed -E 's/-v[0-9]+\.[0-9]+\.md$//')"
  expected_version="$(echo "$base" | sed -E 's/.*-(v[0-9]+\.[0-9]+)\.md$/\1/')"

  [[ "$doc_id" == "$expected_doc_id" ]] || fail "$base doc_id mismatch: got $doc_id expected $expected_doc_id"
  [[ "$version" == "$expected_version" ]] || fail "$base version mismatch: got $version expected $expected_version"
  is_allowed_status "$status" || fail "$base invalid status: $status"
  is_allowed_owner "$owner" || fail "$base invalid owner: $owner"

  [[ "$last_reviewed" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]] || fail "$base invalid last_reviewed format: $last_reviewed"

  expected_source="docs/$base"
  [[ "$source_of_truth" == "$expected_source" ]] || fail "$base source_of_truth mismatch: got $source_of_truth expected $expected_source"
  [[ -f "$ROOT/$source_of_truth" ]] || fail "$base source_of_truth does not exist: $source_of_truth"

  open_items="$(awk '/^- \[ \]/{c++} END{print c+0}' "$file")"
  done_items="$(awk '/^- \[[xX]\]/{c++} END{print c+0}' "$file")"
  total_doc_items=$((open_items + done_items))

  total_open=$((total_open + open_items))
  total_done=$((total_done + done_items))
  total_items=$((total_items + total_doc_items))

  if rg -qi 'Acceptance|Kabul Kriterleri' "$file"; then
    total_with_acceptance=$((total_with_acceptance + 1))
  else
    total_without_acceptance=$((total_without_acceptance + 1))
    missing_acceptance+=("$base")
  fi

  rg -q "\($base\)" "$README_FILE" || fail "README missing link to $base"
done

rg -q "\(status-board.md\)" "$README_FILE" || fail "README missing status-board link"

summary_value() {
  local key="$1"
  awk -v key="$key" '
    index($0, "- " key ": ") == 1 {
      print substr($0, length(key) + 5)
      exit
    }
  ' "$BOARD"
}

board_docs="$(summary_value 'Documents')"
board_open="$(summary_value 'Checklist Items (Open)')"
board_done="$(summary_value 'Checklist Items (Done)')"
board_total="$(summary_value 'Checklist Items (Total)')"
board_with_acceptance="$(summary_value 'Docs with Acceptance/Kabul Section')"
board_without_acceptance="$(summary_value 'Docs without Acceptance/Kabul Section')"

[[ "$board_docs" == "${#DOC_FILES[@]}" ]] || fail "status-board Documents mismatch: got $board_docs expected ${#DOC_FILES[@]}"
[[ "$board_open" == "$total_open" ]] || fail "status-board open mismatch: got $board_open expected $total_open"
[[ "$board_done" == "$total_done" ]] || fail "status-board done mismatch: got $board_done expected $total_done"
[[ "$board_total" == "$total_items" ]] || fail "status-board total mismatch: got $board_total expected $total_items"
[[ "$board_with_acceptance" == "$total_with_acceptance" ]] || fail "status-board with-acceptance mismatch: got $board_with_acceptance expected $total_with_acceptance"
[[ "$board_without_acceptance" == "$total_without_acceptance" ]] || fail "status-board without-acceptance mismatch: got $board_without_acceptance expected $total_without_acceptance"

rows_reported="$(rg -c '^\| \[`' "$BOARD")"
[[ "$rows_reported" == "${#DOC_FILES[@]}" ]] || fail "status-board row count mismatch: got $rows_reported expected ${#DOC_FILES[@]}"

board_missing=()
while IFS= read -r line; do
  board_missing+=("$line")
done < <(awk '
  /^## Missing Acceptance\/Kabul Section$/ { in_section = 1; next }
  /^## / && in_section { exit }
  in_section && /^- `/ {
    line = $0
    sub(/^- `/, "", line)
    sub(/`$/, "", line)
    print line
  }
' "$BOARD")

board_has_none=0
if awk '
  /^## Missing Acceptance\/Kabul Section$/ { in_section = 1; next }
  /^## / && in_section { exit }
  in_section && /^- None$/ { found = 1 }
  END { exit(found ? 0 : 1) }
' "$BOARD"; then
  board_has_none=1
fi

if [[ ${#missing_acceptance[@]} -eq 0 ]]; then
  [[ $board_has_none -eq 1 ]] || fail "status-board missing acceptance section should contain '- None'"
  [[ ${#board_missing[@]} -eq 0 ]] || fail "status-board has unexpected missing-acceptance entries"
else
  [[ $board_has_none -eq 0 ]] || fail "status-board incorrectly reports '- None' for missing acceptance"

  actual_missing="$(printf '%s\n' "${missing_acceptance[@]}" | sort)"
  board_missing_sorted="$(printf '%s\n' "${board_missing[@]}" | sort)"
  [[ "$actual_missing" == "$board_missing_sorted" ]] || fail "status-board missing acceptance list mismatch"
fi

echo "Validation passed for ${#DOC_FILES[@]} docs."
