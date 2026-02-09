---
doc_id: rls-atomic-swap-pattern
version: v3.3
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/rls-atomic-swap-pattern-v3.3.md
---
# RLS Policy Atomic Swap Pattern — v3.3
Rev.3.2’de işaretlenen “RLS değişim penceresi” riskini kapatır.

## 1) Problem
DROP + CREATE arasında kısa pencerede yanlış policy uygulanabilir.

## 2) Çözüm: Atomic Swap
- yeni policy’yi farklı adla oluştur
- test/verify (canary query)
- eski policy’yi DROP
- hepsi tek transaction

## 3) Migration Lint
- RLS içeren migration’lar `SECURITY_REVIEW_REQUIRED` etiketi alır

## 4) Kabul Kriterleri
- [ ] RLS migration’lar atomic
- [ ] migration sonrası cross‑tenant test otomatik
