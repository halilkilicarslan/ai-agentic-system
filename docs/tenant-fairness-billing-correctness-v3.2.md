---
doc_id: tenant-fairness-billing-correctness
version: v3.2
status: active
owner: finance-ops-team
last_reviewed: 2026-02-08
source_of_truth: docs/tenant-fairness-billing-correctness-v3.2.md
---
# Tenant Fairness & Billing Correctness (Redis Degrade) — v3.2
Amaç: Redis degrade/unavailable modlarında “adil kaynak paylaşımı” ve “fatura doğruluğu” uç senaryolarını netleştirmek.

---

## 1) Fairness Model
- Her org için:
  - `max_concurrent_executions`
  - `max_llm_reservation_rps`
- Global:
  - token bucket (cluster) + per-org token bucket

Degrade mod:
- org başına DB fallback cap (örn. 50) + global cap (örn. 500)

---

## 2) Billing Source of Truth
- DB ledger: actual usage
- Redis: reservation + throttling
- Reconciliation job (hourly):
  - reserved - actual delta kontrolü
  - negative delta → refund/adjust

---

## 3) Starvation Prevention
- Queue consumer scheduling:
  - weighted round-robin (org)
  - backlog büyük org’lar küçükleri boğamaz

---

## 4) Acceptance (P1)
- [ ] Per-org throttling
- [ ] Reconciliation job
- [ ] Scheduling policy dokümante
