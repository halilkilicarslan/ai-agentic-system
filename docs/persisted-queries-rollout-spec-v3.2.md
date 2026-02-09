---
doc_id: persisted-queries-rollout-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/persisted-queries-rollout-spec-v3.2.md
---
# Persisted Queries Rollout & Registry — v3.2
Vue 3 UI + CLI/SDK + Spring Boot GraphQL için üretim güvenli PQ operasyon modeli

Bu doküman, “unknown query → reject” riskini **kontrollü rollout** ile sıfıra indirmeyi hedefler.
Normatif anti-replay kuralları için öncelikli referans: `pq-manifest-anti-replay-addon-v3.3.md`.

---

## 1) Terimler
- **PQ**: client query’si hash ile tanımlanır; server hash→query map’i üzerinden çalıştırır.
- **PQ Bundle**: build sırasında çıkan `manifest.json` + opsiyonel `queries.graphql`.
- **PQ Registry**: prod’da allowed hash set’i (imzalı).

---

## 2) PQ Bundle Formatı
`pq-manifest.json`:
- `schema_version`
- `build_id` (git sha)
- `generated_at`
- `queries`: [{ name, hash, operationType }]
- `signature` + `kid`

Kural:
- Manifest **imzalı** (cosign/age/KMS ile). Backend yalnız trusted kid’leri kabul eder.

---

## 3) Pipeline (Staging → Prod)
### 3.1 Staging Auto‑Capture (opsiyonel)
- Staging’de “observed queries” metriği toplanır.
- Yeni query hash’leri “candidate allowlist”e düşer (prod’a otomatik geçmez).

### 3.2 Prod Publish (zorunlu adımlar)
1) UI/CLI build → PQ manifest üret
2) Manifest imzala
3) Registry’ye publish (S3 WORM veya DB append-only)
4) Backend canary instance registry’yi çekip doğrular
5) Canary verify geçti → rollout %100

---

## 4) Grace Window ve Kesinti Önleme
Prod davranışı:
- Normal: unknown hash → **reject (400/403)**
- **Grace Window (rollout sırasında)**:
  - varsayılan süre **2 saat** (opsiyonel en fazla 24 saat)
  - soft accept yalnız manifest içindeki hash’ler için geçerlidir
  - unknown hash her durumda reject edilir
  - soft accept loglanır ve alarm üretir
  - grace biter → strict mod

Not: Grace yalnız “signed manifest present” ise devreye girer; introspection yok.

---

## 5) Client/Server Senkronu
- Frontend/CLI release ile birlikte `pq-manifest.json` dağıtılır.
- Backend registry poll:
  - interval: 30s (jitter)
  - ETag ile düşük maliyet
- UI “schema export + query bundle” paketini DX pack’e bağlar.

---

## 6) Observability ve Alerting
Metrikler:
- `pq_unknown_hash_count{app,version}`
- `pq_grace_accept_count{app,build_id}`
- `pq_registry_fetch_latency_ms`
Alert:
- unknown_hash_rate > 0.1% for 5m (page)
- grace_accept_count > 0 for 5m (ticket)

---

## 7) Rollback
- UI rollback: eski manifest tekrar publish
- Backend rollback: registry pointer (active_set_id) geri alınır
- Grace window otomatik kapanır

---

## Acceptance (P0)
- [ ] Signed PQ manifest
- [ ] Registry storage + active_set switch
- [ ] Canary verify
- [ ] Grace window policy + alerts
