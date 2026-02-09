---
doc_id: runner-backend-security-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/runner-backend-security-spec-v3.2.md
---
# Runner ↔ Backend Security Spec — v3.2
v3.2 odak: drift endpoint abuse, versioned messages, ve PQ/migration dönemlerinde güvenli davranış.

## 0) v3.2 Delta
- Drift endpoint rate-limit/dedup/backpressure (devam)
- Result ingestion: attempt_fence + schema_version check
- Kafka message signature/kid doğrulaması zorunlu

---

## 1) AuthZ
- mTLS identity (SPIFFE)
- runner-scoped JWT (aud=backend, sub=runnerId)

---

## 2) Drift Endpoint Controls
- 1 req/10s/runner (burst 3)
- 60s dedup window
- backpressure 429
