---
doc_id: k8s-cosign-admission-policy
version: v3.3
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/k8s-cosign-admission-policy-v3.3.md
---
# Kubernetes Cosign Admission Policy — v3.3
Rev.3.2’de açık kalan “runtime image admission” boşluğunu kapatır.

## 1) Hedef
CI’da imzalanan image’ın runtime’da da doğrulanması (supply chain son halka).

## 2) Uygulama Seçenekleri
- Kyverno (öneri): verifyImages policy
- Connaisseur: admission controller

## 3) Policy Kuralları (Öneri)
- trusted public keys (KMS‑backed)
- image tag immutable (git SHA)
- SBOM required label
- deny unsigned images (Beta/GA), warn only (MVP)

## 4) Rollout
- MVP: warn
- Beta: enforce + canary namespace
- GA: enforce all namespaces

## 5) Operasyon
- image signing key lifecycle (rotation)
- breakglass: MoD onayı + 1 saat TTL

## 6) Kabul Kriterleri
- [ ] staging enforce çalışıyor
- [ ] unsigned image schedule edilemiyor
- [ ] breakglass audit event üretiyor
