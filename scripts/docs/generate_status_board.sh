#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DOCS_DIR="$ROOT/docs"
OUT="$DOCS_DIR/status-board.md"

DOC_FILES=()
while IFS= read -r line; do
  DOC_FILES+=("$line")
done < <(find "$DOCS_DIR" -maxdepth 1 -type f -name '*-v[0-9].[0-9].md' -print | sort)

if [[ ${#DOC_FILES[@]} -eq 0 ]]; then
  echo "No versioned docs found in $DOCS_DIR" >&2
  exit 1
fi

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

count_open_items() {
  local file="$1"
  awk '/^- \[ \]/{c++} END{print c+0}' "$file"
}

count_done_items() {
  local file="$1"
  awk '/^- \[[xX]\]/{c++} END{print c+0}' "$file"
}

has_acceptance_section() {
  local file="$1"
  rg -qi 'Acceptance|Kabul Kriterleri' "$file"
}

total_open=0
total_done=0
total_items=0
total_with_acceptance=0
total_without_acceptance=0

declare -a rows
declare -a missing_acceptance
declare -a consistency_backlog

for file in "${DOC_FILES[@]}"; do
  base="$(basename "$file")"
  owner="$(frontmatter_value owner "$file")"
  version="$(frontmatter_value version "$file")"
  status="$(frontmatter_value status "$file")"

  open_items="$(count_open_items "$file")"
  done_items="$(count_done_items "$file")"
  total_doc_items=$((open_items + done_items))

  total_open=$((total_open + open_items))
  total_done=$((total_done + done_items))
  total_items=$((total_items + total_doc_items))

  if has_acceptance_section "$file"; then
    acceptance="yes"
    total_with_acceptance=$((total_with_acceptance + 1))
  else
    acceptance="no"
    total_without_acceptance=$((total_without_acceptance + 1))
    missing_acceptance+=("$base")
  fi

  rows+=("| [\`$base\`]($base) | $owner | $version | $status | $done_items/$total_doc_items | $open_items | $acceptance |")
done

if rg -q '24–48 saat|24-48 saat' "$DOCS_DIR/persisted-queries-rollout-spec-v3.2.md"; then
  consistency_backlog+=("PQ grace-window policy still contains legacy 24–48 saat ifadesi.")
fi

if [[ ! -f "$ROOT/ops/action-items.yml" ]]; then
  consistency_backlog+=("Missing ops/action-items.yml referenced by incident process.")
fi

{
  echo "# Docs Status Board"
  echo
  echo "## Summary Metrics"
  echo "- Documents: ${#DOC_FILES[@]}"
  echo "- Checklist Items (Open): $total_open"
  echo "- Checklist Items (Done): $total_done"
  echo "- Checklist Items (Total): $total_items"
  echo "- Docs with Acceptance/Kabul Section: $total_with_acceptance"
  echo "- Docs without Acceptance/Kabul Section: $total_without_acceptance"
  echo
  echo "## Per-Doc Progress"
  echo "| Doc | Owner | Version | Status | Checklist (Done/Total) | Open | Acceptance Section |"
  echo "|---|---|---|---|---:|---:|---|"
  for row in "${rows[@]}"; do
    echo "$row"
  done
  echo
  echo "## Missing Acceptance/Kabul Section"
  if [[ ${#missing_acceptance[@]} -eq 0 ]]; then
    echo "- None"
  else
    for file in "${missing_acceptance[@]}"; do
      echo "- \`$file\`"
    done
  fi
  echo
  echo "## Consistency Backlog"
  if [[ ${#consistency_backlog[@]} -eq 0 ]]; then
    echo "- No known critical consistency issues."
  else
    for item in "${consistency_backlog[@]}"; do
      echo "- $item"
    done
  fi
} > "$OUT"

echo "Generated $OUT"
