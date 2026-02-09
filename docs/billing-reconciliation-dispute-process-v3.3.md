---
doc_id: billing-reconciliation-dispute-process
version: v3.3
status: active
owner: finance-ops-team
last_reviewed: 2026-02-08
source_of_truth: docs/billing-reconciliation-dispute-process-v3.3.md
---
# Billing Reconciliation & Dispute Process — v3.3
Rev.3.2 reconciliation/billing correctness’in müşteri destek boyutunu tamamlar.

## 1) Ledger Kaynakları
- Redis reservation (ephemeral)
- DB ledger (source of truth)
- Hourly reconciliation job

## 2) Reconciliation Çıktıları
- delta (reserved vs actual)
- adjustment events (refund/charge)
- reason codes (REDIS_OUTAGE, RETRY, DUP_ATTEMPT_REJECTED)

## 3) Müşteri Raporu
- org/project/user/task_type kırılımı
- provider breakdown
- adjustment summary

## 4) Dispute Süreci
- ticket açma (execution_id veya invoice line)
- 5 iş günü içinde yanıt
- evidence pack linki (redacted)

## 5) Kabul Kriterleri
- [ ] reason codes standard
- [ ] adjustment audit events var
- [ ] dispute SLA tanımlı
