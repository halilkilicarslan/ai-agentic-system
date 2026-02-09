---
doc_id: ha-dr-strategy
version: v3.2
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/ha-dr-strategy-v3.2.md
---
# HA / DR Strategy — v3.2
v3.2 odak: “vNext transition plan” + WORM replication doğrulaması; MVP scope freeze ile uyum (MVP’de multi-region yok).

## 0) v3.2 Delta
- MVP: single region + tested backups
- Beta/GA: active-passive multi-region
- failover drill planı (staging monthly, prod quarterly partial)
- WORM object lock policy preserved checklist

Ref: `mvp-scope-freeze-v3.2.md`.
