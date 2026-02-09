---
doc_id: audit-key-rotation-runbook
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/audit-key-rotation-runbook-v3.2.md
---
# Audit Key Rotation Runbook — v3.2
Amaç: verify job CRITICAL paging’in “yanlış sırayla rotation” yüzünden pager fatigue üretmesini engellemek.

---

## 1) Ön Koşullar
- audit_key_registry ACTIVE/GRACE/RETIRED çalışıyor
- verify job WARNING/CRITICAL ayrımı aktif

---

## 2) Zorunlu Sıra
1) **Publish new kid** (status=ACTIVE) — eski kid ACTIVE kalır
2) Canary verify: canary backend new kid ile verify eder
3) Rollout: backend instances update
4) **Old kid → GRACE** (7 gün)
5) 7 gün sonunda old kid → RETIRED

Kural:
- Old kid GRACE/RETIRED yapılmadan önce canary verify “OK” olmalı.

---

## 3) Alarmlar
- verify WARNING: auto retry (5 dk) max 3
- verify CRITICAL: immediate page + rotation freeze

---

## 4) Rollback
- active kid set’i eskiye alınır
- new kid status GRACE yapılır (silinmez)
- incident postmortem template doldurulur

---

## Acceptance (P1)
- [ ] Runbook adımları ops runbook’a linkli
- [ ] Canary zorunlu
- [ ] Rotation freeze mekanizması
