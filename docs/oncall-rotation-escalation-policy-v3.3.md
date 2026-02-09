---
doc_id: oncall-rotation-escalation-policy
version: v3.3
status: active
owner: sre-team
last_reviewed: 2026-02-08
source_of_truth: docs/oncall-rotation-escalation-policy-v3.3.md
---
# On‑Call Rotation & Escalation Policy — v3.3
Bu doküman Rev.3.2 incelemelerinde açık kalan “on‑call rotation / response SLA” kararlarını tanımlar.

## 1) Amaç
Burn‑rate alarmlarının “insana ulaşmaması” riskini kaldırmak; olaylara standart yanıt süresi getirmek.

## 2) Kapsam
- Backend, Runner, LLM Gateway, Queue/Redis, Observability, Audit/Forensics

## 3) Rota
- **Primary**: 1 kişi
- **Secondary**: 1 kişi
- **Manager‑on‑Duty (MoD)**: escalation için
- Haftalık rotasyon (Pazartesi 10:00 → Pazartesi 10:00, Europe/Istanbul)

## 4) Severity ve Yanıt SLA
| Sev | Tanım | ACK | İlk Aksiyon | Güncelleme |
|---|---|---:|---:|---:|
| P1 | müşteri etkisi + SLO ihlali / güvenlik olayı | 5 dk | 15 dk | 30 dk |
| P2 | degrade / pilot etkisi / ciddi regresyon | 15 dk | 60 dk | 2 saat |
| P3 | düşük etkili, takip gerektirir | 1 saat | 1 iş günü | günlük |
| P4 | bilgi | yok | yok | yok |

## 5) Escalation Timeline
- P1: Primary (5 dk) → Secondary (10 dk) → MoD (15 dk) → Head of Eng (30 dk)
- P2: Primary (15 dk) → Secondary (60 dk) → MoD (2 saat)

## 6) İletişim Kanalları
- PagerDuty/OpsGenie: paging
- #incident‑warroom: chat
- Status page: müşteri bilgilendirme (P1’de zorunlu)

## 7) Handoff Checklist
- açık alarmlar
- riskli deploy/migration
- legal hold açık execution’lar
- PQ active_set rollout durumu

## 8) Kabul Kriterleri
- [ ] Rotation schedule yayınlandı
- [ ] Paging entegrasyonu çalışıyor (test page)
- [ ] P1/P2 playbook’lar kime gideceği net
