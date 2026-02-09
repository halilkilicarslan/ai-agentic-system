---
doc_id: database-architecture
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/database-architecture-v3.2.md
---
# Database Architecture (PostgreSQL + RLS) — v3.2
v3.2 odak: **şema evrimi**, **migration güvenliği**, **RLS policy değişiklik yönetimi**, **audit key rotation**, **legal hold state’leri**.

## 0) v3.2 Delta
- Flyway policy + 2-faz migration şablonları (add/remove/backfill)
- audit_key_registry + rotation runbook
- legal hold: HOLD_PENDING, PRESERVED, CLEANED state’leri
- provider policy/health tabloları (allowlist + status)

---

## 1) Migration Policy
Araç: Flyway (öneri)
- migration immutable
- index create CONCURRENTLY
- backfill idempotent + rate limited

Detay: `schema-evolution-versioning-spec-v3.2.md`.

---

## 2) RLS (Tenant Isolation)
- app.current_org_id set edilmeden query yok
- cross-tenant negative test suite zorunlu

---

## 3) Audit Keys
- audit_key_registry (ACTIVE/GRACE/RETIRED)
- verify job ACTIVE+GRACE ile doğrular
Runbook: `audit-key-rotation-runbook-v3.2.md`.

---

## 4) Legal Hold & Forensics
- executions.preserve flag
- state machine ekleri: HOLD_PENDING → PRESERVED → CLEANED
Detay: `legal-hold-forensics-lifecycle-spec-v3.2.md`.
