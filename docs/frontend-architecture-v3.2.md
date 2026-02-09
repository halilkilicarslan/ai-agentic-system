---
doc_id: frontend-architecture
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/frontend-architecture-v3.2.md
---
# Frontend Architecture (Vue 3) — v3.2
v3.2, istemci tarafında **Persisted Query pipeline** ve **schema deprecation** uyumunu “ürünleştirir”.

## 0) v3.2 Delta
- PQ bundle üretimi (build-time) + signed manifest publish
- Unknown query davranışı: strict + grace window sadece rollout’ta
- Deprecation uyarıları: UI telemetry + release notes entegrasyonu
- Diagnostics bundle export (redacted) ve correlationId standardı

---

## 1) İstemci Sözleşmesi
- GraphQL yalnız PQ hash ile çağrılır (prod)
- UI build çıktısı: `pq-manifest.json` (signed)

Detay: `persisted-queries-rollout-spec-v3.2.md`.

---

## 2) Auth & WS
- Access TTL 2–5 dk, refresh rotation
- jti denylist (server) ile replay penceresi kapatılır
- WS periodic re-validation (2 dk)

---

## 3) UX: Rate Limit / Provider Restriction
- 429: retry-after göster, reconnect backoff stabilize
- FAILED_PROVIDER: allowed providers + health panel

---

## 4) DX / Supportability
- CorrelationId her ekranda
- “Export diagnostics bundle” (redacted) butonu

DX ayrıntısı: `developer-experience-pack-v3.2.md`.
