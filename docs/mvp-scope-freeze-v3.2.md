---
doc_id: mvp-scope-freeze
version: v3.2
status: active
owner: product-team
last_reviewed: 2026-02-08
source_of_truth: docs/mvp-scope-freeze-v3.2.md
---
# MVP Scope Freeze & Delivery Plan — v3.2
Amaç: 25+ spec’in MVP’yi “ezmesini” engellemek; Beta/GA için net faz ayrımı

---

## 1) Ürün Tanımı (MVP)
“MVP” = **güvenli execution + temel gözlemlenebilirlik + sınırlı tool set + tek LLM provider** ile uçtan uca çalışan sistem.

**MVP çıkışı**: 1 proje / 1 org (multi-tenant şema hazır; yalnız 1 tenant aktif)

---

## 2) MVP (P0) — Mutlaka
### 2.1 Çekirdek akış
- Backend source-of-truth + GraphQL
- Queue (Kafka) + DLQ
- Runner + workspace isolation + seccomp tier selection (en az PROCESS/MINIMAL)
- Tool engine (allowlist + effect_class)
- Gate pipeline (min 2 gate): unit tests + SAST (Semgrep/benzeri)

### 2.2 Güvenlik
- RLS (PostgreSQL) aktif
- Runner intent signature verify
- Default deny egress (en az “LLM + registry” allow)
- Audit hash-chain + signature + WORM export (minimal)

### 2.3 Operasyon
- CorrelationId end-to-end
- Basic dashboards: queue depth, execution success rate, budget usage
- Runbook: stuck exec, DLQ triage, disk full, audit verify CRITICAL

### 2.4 LLM
- Tek provider (Claude) + hard token limit + reservation store (Redis)
- Provider allowlist policy

---

## 3) MVP’de “Hard NO” (P0)
- Marketplace/3rd party plugin store
- Multi-region DR
- Cluster-wide circuit breaker state
- Advanced replay/VCR (post-MVP)
- Fully automated key rotation (min manual-runbook ile)

---

## 4) Beta (P1/P2)
- Provider degrade-aware routing
- LLM response caching
- Plugin admission controller (first-party only)
- Legal hold / forensics workflow
- Perf/load baseline + scale rules (HPA)

---

## 5) GA (v1.0)
- Enterprise SSO + audit export paketleri
- Multi-region active-passive
- Marketplace governance + emergency revoke (tam)
- Advanced policy engine (tenant tiered pools)

---

## 6) Timeline (Öneri)
- Sprint 1–2: MVP P0 güvenlik + core flow
- Sprint 3: Observability + runbook + DX quickstart
- Sprint 4: Stabilizasyon + pilot

---

## Acceptance (P0)
- [ ] MVP “Hard NO” listesi proje planına işlendi
- [ ] P0 kapsam dışında kalan maddeler backlog’a taşındı
- [ ] Pilot kriterleri (SLO, limits) yazıldı
