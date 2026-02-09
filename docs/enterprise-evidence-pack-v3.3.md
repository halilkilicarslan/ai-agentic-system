---
doc_id: enterprise-evidence-pack
version: v3.3
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/enterprise-evidence-pack-v3.3.md
---
# Enterprise Evidence Pack — v3.3
Bu doküman satış/güvenlik incelemeleri için “kanıt paketini” standartlaştırır.

## 1) Paket İçeriği
- RLS cross‑tenant negative test raporu (son 7 gün)
- PQ canary verify raporu (son rollout)
- Seccomp canary + violation metriği
- Audit verify raporu (hash‑chain + key rotation)
- Load test baseline (normal + degrade)
- Image admission policy enforcement raporu

## 2) Format
- tek zip (redacted)
- imzalı manifest (who/when)
- retention: 12 ay (pilot), enterprise: 7 yıl

## 3) Üretim Sıklığı
- haftalık otomatik
- her release sonrası otomatik

## 4) Kabul Kriterleri
- [ ] tek komutla export
- [ ] PII redaction doğrulandı
