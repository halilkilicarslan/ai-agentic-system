---
doc_id: performance-loadtest-plan
version: v3.2
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/performance-loadtest-plan-v3.2.md
---
# Performance & Load Test Plan (Baseline) — v3.2
Amaç: v3.1’de sayısallaşan limitlerin “kanıta” bağlanması ve SLA/SLO için baseline oluşturmak.

---

## 1) Hedeflenen Baseline (MVP)
### 1.1 Latency
- Execution submit → RUNNING: p95 < 5s (queue+dispatch)
- LLM reservation: p95 < 200ms (normal), < 2s (degrade)
- GraphQL queries: p95 < 300ms (read), p95 < 800ms (mutations)

### 1.2 Throughput
- 100 concurrent executions (MVP target)
- 500 req/s GraphQL (org aggregate) (rate limit altında)

### 1.3 Reliability
- execution_success_rate >= 99.5% (7 gün rolling)
- DLQ rate < 0.1%

---

## 2) Test Matrisleri
### 2.1 Backend GraphQL
- persisted queries ON
- peak: 2x burst
- DoS rejection doğrulaması (depth/complexity)

### 2.2 Queue/Runner
- at-least-once redelivery senaryoları
- rebalance stres testi
- fencing token ihlali (old attempt result) → reject

### 2.3 Sandbox/Tool
- MINIMAL vs PROCESS overhead karşılaştırması
- cold start: image pull (pre-pull ON/OFF)

### 2.4 LLM Budget
- Redis normal/degrade/unavailable mod simülasyonu
- tenant fairness: N org, eşit limitler (starvation var mı?)

---

## 3) Araçlar
- Load: k6 (HTTP/WS), Gatling (alternatif)
- Tracing: OpenTelemetry + Tempo/Jaeger
- Metrics: Prometheus + Grafana
- Chaos: toxiproxy (network), kube-monkey (opsiyon)

---

## 4) Çıktılar
- Baseline raporu (grafikler + tablo)
- Limit tuning önerileri
- “Go/No-Go” checklist

---

## Acceptance (P1)
- [ ] k6 senaryoları repo’da
- [ ] 3 koşu: normal / degrade / failover
- [ ] Baseline raporu yayınlandı
