---
doc_id: audit-immutability-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/audit-immutability-spec-v3.2.md
---
# Audit Immutability Spec — v3.2
v3.2 odak: key rotation runbook ile verify false-positive/CRITICAL ayrımını “operasyonel olarak güvenli” hale getirmek; ayrıca PQ rollout ve migrations ile audit kanıt zincirini korumak.

## 0) v3.2 Delta
- Audit key rotation zorunlu sıra + rotation freeze
- Verify scheduling export dependency
- Severity model (WARNING/CRITICAL) + pager fatigue önlemleri

Ref: `audit-key-rotation-runbook-v3.2.md`.

---

## 1) Hash-chain + Signature
- tool-call/gate-result → hash-chain
- per-execution signature (kid)
- WORM object storage export

---

## 2) Verify Job
- ACTIVE + GRACE keys ile doğrular
- WARNING: retry (5 dk, max 3)
- CRITICAL: page + rotation freeze
