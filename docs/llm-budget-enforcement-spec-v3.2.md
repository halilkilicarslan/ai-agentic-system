---
doc_id: llm-budget-enforcement-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/llm-budget-enforcement-spec-v3.2.md
---
# LLM Budget Enforcement Spec — v3.2
v3.2 odak: Redis degrade fairness, billing correctness, ve operasyonda “pause/degrade/rebuild” semantiğinin kanıta bağlanması.

## 0) v3.2 Delta
- Tenant fairness + reconciliation job
- Degrade/unavailable davranışları runbook’a bağlandı
- Provider restriction + FAILED_PROVIDER
- Perf baseline metrik hedefleri load test planına bağlandı

Ref: `tenant-fairness-billing-correctness-v3.2.md` ve `performance-loadtest-plan-v3.2.md`.

---

## 1) Failure Modes
- UNAVAILABLE: pause new executions
- DEGRADED: DB fallback caps (per-org ve global)
- DATA LOSS: rebuild from DB ledger

---

## 2) Enforcement
- hard token limit (per task)
- reservation + actual ledger reconciliation (hourly)
