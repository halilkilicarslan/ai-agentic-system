---
doc_id: operations-runbook
version: v3.2
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/operations-runbook-v3.2.md
---
# Operations Runbook — v3.2
v3.2 odak: **versioning rollout playbook**, **PQ incidentleri**, **migration/backfill olayları**, **legal hold/forensics**, **burn-rate SLO**.

## 0) v3.2 Delta
- Release ordering playbook (DB→services→clients→producer switch)
- PQ unknown hash incident prosedürü (grace/rollback)
- Migration/backfill safety playbook
- Legal hold preserve/cleanup yarış senaryoları
- Baseline perf test “go/no-go” checklist linkleri

---

## 1) Versioned Rollout Playbook
- Consumer accept-both önce
- Producer switch en son
- Cleanup 2 release sonra

Ref: `schema-evolution-versioning-spec-v3.2.md`.

---

## 2) PQ Incident (P0)
Semptom: pq_unknown_hash_count artışı
Aksiyon:
1) active_set_id doğrula
2) rollback manifest publish
3) grace window (varsa) süre kontrolü
Ref: `persisted-queries-rollout-spec-v3.2.md`.

---

## 3) Migration/Backfill Incident
- lock/slow query → pause + rollback planı
- backfill job rate limit + progress table

---

## 4) Legal Hold
- preserve=true execution’lar cleanup edilmez
- snapshot başarısız → HOLD_PENDING alarm + retry
Ref: `legal-hold-forensics-lifecycle-spec-v3.2.md`.

---

## 5) SLO Burn-rate
- 1h burn > 14.4x page
- 6h burn > 6x ticket
