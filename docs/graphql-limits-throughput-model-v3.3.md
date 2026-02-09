---
doc_id: graphql-limits-throughput-model
version: v3.3
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/graphql-limits-throughput-model-v3.3.md
---
# GraphQL Limits vs Throughput Model — v3.3
Rev.3.2’deki “rate‑limit ile throughput hedefi gerilimi”ni netleştirir.

## 1) Varsayım Seti
- Org başına limit: 100 req/s (burst 2x/10s)
- User başına limit: 10 req/s
- Hedef: 500 req/s aggregate

## 2) Tutarlılık Koşulu
500 req/s ancak:
- en az 5 org aynı anda (5×100) veya
- limitler plan‑weight ile dinamik (enterprise org > 100 req/s)

## 3) Test Senaryosu
- 10 org, org başına 50 req/s (stabil)
- burst: 2x/10s
- PQ hit ratio %95

## 4) Kabul Kriterleri
- load test raporunda org/user dağılımı açık
- limit tuning kararları ADR ile kayıtlı
