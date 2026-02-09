---
doc_id: incident-postmortem-process
version: v3.3
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/incident-postmortem-process-v3.3.md
---
# Incident Post‑Mortem Process (Blameless RCA) — v3.3
Bu doküman, Rev.3.2 incelemelerinde “organizasyonel açık” olarak kalan **incident post‑mortem** ihtiyacını kapatır ve platformun operasyonel olgunluğunu 10/10 seviyesine taşımayı hedefler.

## 1) Kapsam ve Zorunluluk
### 1.1 Hangi olaylar için zorunlu?
- **P1**: müşteri etkisi + SLO ihlali (burn‑rate page) veya güvenlik olayı
- **P2**: tekrarlayan problem, önemli regresyon, significant near‑miss
- **Security**: Severity ≥ Medium tüm olaylar (P0/P1 gibi değerlendirilir)

### 1.2 Zaman çizelgesi (SLA)
- **T+0–60 dk**: Stabilize (stop the bleeding), “initial summary” yayınla
- **T+24 saat**: İlk timeline + veri toplama tamam
- **T+5 iş günü**: Post‑mortem dokümanı finalize + action item’lar backlog’a işlendi
- **T+30 gün**: Action item kapanış kontrolü (evidence link zorunlu)

## 2) Roller ve Sorumluluklar
- **Incident Commander (IC)**: koordinasyon, kararlar, iletişim
- **Ops Scribe**: timeline tutar, kanıtları toplar
- **Service Owner(s)**: RCA analizi, fix planı
- **Security Owner**: güvenlik boyutu varsa (audit, exfil, policy)
- **Approver (Eng Manager / Head of Eng)**: final onay

## 3) Blameless RCA Şablonu (Template)
### 3.1 Özet (5 satır)
- Impact: kim etkilendi, ölçüm (org count, duration)
- Severity: P1/P2
- Primary symptom: SLI/SLO hangi metrikte bozuldu?
- Trigger: deploy/migration/provider outage vb.
- Current status: resolved/mitigated

### 3.2 Timeline (UTC + local)
- T‑0: deployment / config change
- T+X: alarm tetiklendi (alarm adı + link)
- T+Y: mitigasyon adımı
- T+Z: fully resolved

### 3.3 What happened?
- Teknik anlatım (sistem akışı üzerinden)
- CorrelationId örnekleri (redacted)
- Execution state örnekleri (attempt_fence vs.)

### 3.4 Root Cause(s) ve Contributing Factors
- Root cause (tek cümle + kanıt linki)
- Contributing factors (en fazla 5)
- Neden “daha önce” yakalanmadı? (test/monitoring gap)

### 3.5 Corrective Actions (Action Items)
Her item için:
- Açıklama
- Owner
- Due date
- Severity (P0/P1/P2)
- Evidence (PR link, dashboard, runbook güncellemesi)

### 3.6 Lessons Learned
- 3 madde: tekrarını engelleyen değişiklikler
- 3 madde: süreç iyileştirme

## 4) Action Item Yönetimi
- Action item’lar **repo içinde** takip edilir: `ops/action-items.yml`
- Her item: `id`, `owner`, `due`, `status`, `evidence_url`
- Sprint planning’de otomatik import (Jira/GitLab issue)

## 5) Post‑Mortem → Runbook Feedback Loop
- Runbook güncellemesi **zorunlu**: ilgili playbook’a “What we changed” bölümü eklenir
- İzleme: post‑mortem başına en az 1 runbook update

## 6) Güvenlik Olaylarında Ek Gereksinimler
- Audit evidence: hash‑chain verify raporu
- Legal hold: preserve snapshot reference
- Secret compromise: revoke SLA ve kapsam raporu

## 7) Kabul Kriterleri (Go/No‑Go)
- [ ] P1 olaylar için 5 iş günü içinde doc
- [ ] Action item’ların %100’ü backlog’a işlendi
- [ ] Runbook update linki var
- [ ] Evidence linkleri mevcut
