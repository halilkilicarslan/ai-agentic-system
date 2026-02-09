---
doc_id: pq-manifest-anti-replay-addon
version: v3.3
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/pq-manifest-anti-replay-addon-v3.3.md
---
# PQ Manifest Anti‑Replay Addendum — v3.3
Rev.3.2’de önerilen “manifest replay” riskini azaltmak için registry kuralları.

## 1) Build ID Monotonic Enforcement
- registry `active_set` switch yalnız monotonic **build_id** ile
- rollback için explicit `rollback_authorized=true` + MoD approval

## 2) Grace Window Daraltma
- grace süresi default **2 saat** (opsiyonel max 24h)
- grace’te “soft accept” yalnız manifest içindeki hash’ler için
- unknown hash hala reject (grace sadece “rollout mismatch” için)

## 3) Telemetry
- pq_unknown_hash_count
- pq_grace_mode_enabled
- pq_manifest_rollback_count

## 4) Kabul Kriterleri
- [ ] build_id monotonic kuralı enforcement
- [ ] rollback ayrı prosedürle mümkün
- [ ] grace 2h default
