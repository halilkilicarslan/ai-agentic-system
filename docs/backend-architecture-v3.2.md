---
doc_id: backend-architecture
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/backend-architecture-v3.2.md
---
# Backend Architecture (Spring Boot + GraphQL) — v3.2
Bu doküman v3.1 üzerine v3.2 “enterprise ürünleştirme” gereksinimlerini ekler: **schema/versioning**, **persisted queries rollout**, **compatibility gates**, **release ordering**, ve **operasyonel kontratlar**.

## 0) v3.2 Delta
- GraphQL: deprecation policy + schema diff CI gate + PQ zorunlu prod uyum süreci
- Kafka: versioned envelope + schema registry/compat matrisi
- DB: Flyway policy + 2-faz migration şablonları
- Release ordering: DB → accept-both services → clients → producer switch → cleanup
- API surface: “compat checklist” zorunlu

---

## 1) Runtime Bileşen Sınırları
- Backend = Source of Truth (Execution/Attempt/Policy/Quota state)
- Runner = execution runtime (sandbox + tools) + result reporting
- LLM Gateway = provider routing + budget enforcement integration (policy-first)
- UI/CLI = PQ bundle ile konuşan istemci

---

## 2) GraphQL API: Evrim ve DoS
### 2.1 DoS (prod hard limits)
- Introspection: disabled
- Persisted Queries: required
- Depth: 10
- Complexity: 1000
- Rate limit: 10 req/s/user, 100 req/s/org (burst 2x/10s)
- Mutations: 5 req/s/user, 50 req/s/org

### 2.2 Schema evolution
- Breaking change: **deprecate → shadow → remove** (min 2 release)
- CI gate: schema diff breaking → merge block
- Deprecation telemetry: deprecated field usage %

PQ rollout ayrıntısı: `persisted-queries-rollout-spec-v3.2.md`.

---

## 3) Execution State Machine (özet)
- CREATED → QUEUED → STARTING → RUNNING → COMMITTING → COMPLETED
- Terminal fail: FAILED, FAILED_PROVIDER, CANCELED, STALE, QUARANTINED
- Forensics: HOLD_PENDING → PRESERVED → CLEANED (bkz. legal hold spec)

---

## 4) Kafka Contract (versioned envelope)
Tüm message’lar envelope ile:
- schema_version (semver)
- message_type
- produced_at, ttl_ms
- signature, kid
- payload (json)

Compat matrisi: consumer vN, vN-1 destekler.
Detay: `schema-evolution-versioning-spec-v3.2.md`.

---

## 5) Idempotency / Attempt Fencing
- attempt_fence monotonic
- backend ingestion: old attempt result reject
- queue redelivery: at-least-once + compensation sınıfları

---

## 6) Release Ordering (prod)
1) DB migrations (safe)
2) Backend accept-both
3) Runner/workers accept-both
4) UI/CLI + PQ bundle
5) Producer switch (new schema)
6) Cleanup (remove old)

---

## 7) Acceptance (P0)
- [ ] GraphQL schema diff gate
- [ ] PQ registry + signed manifest
- [ ] Kafka envelope + compat checks
- [ ] Flyway/Liquibase pipeline
- [ ] Release ordering runbook maddesi
