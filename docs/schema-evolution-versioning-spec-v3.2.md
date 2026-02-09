---
doc_id: schema-evolution-versioning-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/schema-evolution-versioning-spec-v3.2.md
---
# Schema Evolution & Versioning Strategy — v3.2
AI Odaklı Güvenli Execution Platform (Spring Boot + GraphQL + Kafka + PostgreSQL)

Bu doküman, v3.1 incelemelerinde “artık mimari değil, evrim/operasyon” sınıfında kalan P0 açıkları kapatır:
- **DB şema evrimi** (geriye uyumluluk, migration politikası)
- **GraphQL evrimi** (breaking-change gate, deprecation, persisted query uyumu)
- **Queue/message şema evrimi** (compat matrisi, schema registry, versioned envelopes)
- **Client senkronu** (UI/CLI/SDK dağıtım sırası)

---

## 1) İlkeler (Non‑Negotiables)
1. **Geriye uyumluluk varsayılan**: breaking değişiklik ancak “iki faz” ile.
2. **Tek kaynaklı sözleşme**: API/mesaj/DB değişiklikleri aynı PR’da “compat checklist” ile gelir.
3. **Runtime’da fail‑closed, rollout’ta fail‑safe**:
   - prod runtime: uygunsuz/unknown input reject
   - rollout süreci: grace period + canary + hızlı rollback

---

## 2) DB Schema Evolution (PostgreSQL) — Flyway Policy
### 2.1 Araç ve düzen
- Araç: **Flyway** (öneri) veya Liquibase (alternatif)
- Kural: her migration **immutable** (değiştirilmez), yeni migration ile düzeltme yapılır.
- Naming: `VYYYYMMDDHHMM__short_desc.sql`

### 2.2 “2‑faz” değişiklik şablonları
**Kolon ekleme**
1) Add nullable column + default yok
2) App dual-write (eski+yeniyi yazar)
3) Backfill job (idempotent)
4) Read switch (yeni kolondan oku)
5) Enforce NOT NULL/constraint
6) Remove old field (son faz)

**Kolon silme**
- “soft remove” → kullanım metriği 0 → drop (en erken 2 release sonra)

**Enum genişletme**
- DB enum yerine lookup table / text + check constraint tercih
- Eğer enum şartsa: add new values (safe), remove never (breaking)

### 2.3 Migration güvenlik kapıları
- `migration-lint`: lock alınmış tablolar, uzun süren index create → `CONCURRENTLY` zorunlu
- `backfill` işleri: rate limit + progress table
- “RLS policy changes”: staging canary + cross-tenant negative test suite zorunlu

---

## 3) GraphQL Evolution Policy
### 3.1 Versioning yaklaşımı
- **Tek endpoint**, “schema version” header: `X-Schema-Version: 2026-02-xx` (opsiyonel)
- Breaking değişiklikler: **deprecate → shadow → remove** (min 2 release)

### 3.2 Deprecation kuralları
- Alan/fonksiyon kaldırma: önce `@deprecated(reason, since)` ile işaretlenir
- UI/CLI/SDK release notlarında “removal date” zorunlu
- Deprecation metrikleri: deprecated field usage % (org bazlı)

### 3.3 Breaking-change CI gate
CI’de şu kontroller:
- `graphql-schema-diff`: breaking diff varsa merge **blok**
- allowlist: yalnız “feature flag off by default” ile breaking change (çok istisnai)

---

## 4) Persisted Queries (PQ) ile Evrim Uyumu
- PQ zorunluluğu prod’da kalır.
- Yeni query’ler “PQ bundle” ile dağıtılır (bkz. `persisted-queries-rollout-spec-v3.2.md`).
- Schema değişikliklerinde: PQ bundle **schema ile birlikte** publish edilir.
- “Unknown query → reject” davranışı ancak **grace window** dışında.

---

## 5) Queue/Message Schema Evolution
### 5.1 Versioned envelope
Her Kafka mesajı şu envelope ile taşınır:
- `schema_version` (semver: 1.2.0)
- `message_type` (EXEC_INTENT, EXEC_RESULT, HEARTBEAT…)
- `produced_at`, `ttl_ms`
- `signature`, `kid` (imza için)
- `payload` (json)

### 5.2 Compat matrisi
- Producer `vN` → Consumer `vN` ve `vN-1` destekler (min 1 versiyon geriye)
- Breaking değişiklik: önce consumer deploy + “accept both”, sonra producer upgrade.

### 5.3 Schema Registry
- JSON schema’lar repo içinde + opsiyonel Confluent Schema Registry
- CI: schema change → compat check (backward compatible mı?)

---

## 6) Release Ordering (prod)
1) DB migration (safe)
2) Backend (accept both)
3) Runner/Workers (accept both)
4) Frontend/CLI (new features)
5) Producer switch (new schema)
6) Cleanup phase (remove old)

---

## 7) Acceptance Checklist (P0)
- [ ] Flyway/Liquibase pipeline + rollback prosedürü
- [ ] GraphQL schema diff CI gate
- [ ] Kafka envelope + schema_version alanı
- [ ] Compat matrisi dokümante
- [ ] Release ordering runbook maddesi
