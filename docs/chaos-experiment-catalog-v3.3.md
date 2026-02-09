---
doc_id: chaos-experiment-catalog
version: v3.3
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/chaos-experiment-catalog-v3.3.md
---
# Chaos Experiment Catalog — v3.3
Bu doküman Rev.3.2’de “kısmen” kalan chaos/operational edge‑case doğrulamasını kataloglaştırır.

## 1) Amaç
- Dağıtık sistem edge‑case’leri kontrollü şekilde test etmek
- Blast radius’ı sınırlamak
- Başarı kriterlerini ölçmek (SLO, data correctness, billing correctness)

## 2) Ortam
- Staging: haftalık
- Prod: çeyreklik (kısıtlı blast radius, MoD onayı)

## 3) Deney Kataloğu
### EXP‑01 Runner Crash During COMMITTING
- Inject: runner pod kill
- Expect: attempt_fence late result reject, requeue policy safe class
- Success: no double side‑effect, audit chain consistent

### EXP‑02 Kafka Rebalance Storm
- Inject: consumer scale up/down
- Expect: no stuck executions; DLQ < 0.1%
- Success: p95 latency < target

### EXP‑03 Redis Unavailable → Degrade Mode
- Inject: block Redis
- Expect: pause new reservations, DB fallback caps
- Success: billing correctness preserved

### EXP‑04 Postgres Read‑Only Failover
- Inject: force read‑only mode
- Expect: new executions rejected, running attempts safe stop
- Success: no inconsistent state transitions

### EXP‑05 PQ Registry Bad Rollout
- Inject: publish wrong active_set
- Expect: unknown hash alarms, rollback manifest < 10 dk
- Success: no arbitrary queries (PQ required)

## 4) Abort Criteria
- staging’de P1 etkisi: stop
- data corruption: stop + legal hold preserve sample

## 5) Evidence Output
- report: timeline, metrics, pass/fail
- runbook update mandatory

## 6) Kabul Kriterleri
- [ ] EXP‑01..05 staging’de geçti
- [ ] En az 1 prod “game day” yapıldı (kısıtlı)
