---
doc_id: tco-pricing-validation
version: v3.3
status: active
owner: finance-ops-team
last_reviewed: 2026-02-08
source_of_truth: docs/tco-pricing-validation-v3.3.md
---
# TCO Model & Pricing Validation — v3.3
Bu doküman Rev.3.2’de açık kalan “TCO / pricing validasyonu” boşluğunu kapatır. Amaç: MVP/pilot öncesi **marginal cost** ve **plan fiyat** doğrulaması.

## 1) Hedef Çıktılar
- Aylık sabit maliyet (infra + observability + storage)
- Execution başına değişken maliyet (compute + LLM tokens + storage)
- Plan fiyatları için minimum margin (%30 öneri)
- Pilot için “cost transparency” raporu

## 2) Maliyet Kalemleri (Model)
### 2.1 Compute
- Backend nodes
- Runner pool (avg concurrency, peak)
- LLM gateway nodes

### 2.2 Data/Queue
- Postgres (primary + replica, IOPS)
- Kafka brokers
- Redis (Sentinel/Cluster)

### 2.3 Storage
- Artifact storage + WORM forensics
- Log storage
- Trace storage

### 2.4 Network
- Egress (LLM providers, forensics download)
- Inter‑AZ traffic

## 3) Ölçümleme Metodu
- 7 gün “dogfood” telemetri:
  - execution_count/day
  - avg wall time
  - avg CPU seconds
  - tokens/day
  - artifacts GB/day
- Load test baseline (normal + degrade koşu) ile scaling etkisi ölçülür.

## 4) Marginal Cost Formülü (Öneri)
- **ComputeCostPerExecution** = (RunnerCPUSeconds * $/CPU‑sec) + (RunnerRAMSeconds * $/GB‑sec)
- **LLMCostPerExecution** = Σ(provider_tokens * provider_price_per_token)
- **StorageCostPerExecution** = (artifact_bytes + logs_bytes) * $/GB‑month prorate
- **Total** = compute + llm + storage + allocated fixed (pro‑rata)

## 5) Pricing Guardrails
- Soft limit: warning + throttle
- Hard limit: reject new executions
- Degrade mode: DB fallback caps (billing correctness korunur)

## 6) Pilot Deliverables
- “Monthly Cost Estimate” dashboard
- “Invoice Preview” export (CSV)
- Dispute süreci referansı (bkz. reconciliation/dispute spec)

## 7) Kabul Kriterleri
- [ ] 7 günlük dogfood verisiyle TCO hesaplandı
- [ ] Plan fiyatları margin ≥ %30
- [ ] Pilot müşteriye cost transparency raporu hazır
