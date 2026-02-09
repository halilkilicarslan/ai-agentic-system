---
doc_id: legal-hold-forensics-lifecycle-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/legal-hold-forensics-lifecycle-spec-v3.2.md
---
# Legal Hold & Forensics Lifecycle — v3.2
Amaç: “cleanup verification” ile “forensic preserve / legal hold” arasında yarış (race) ve veri kaybını engellemek.

---

## 1) Yeni Kavramlar
- **LEGAL_HOLD**: belirli execution/workspace/artifact’ların silinmesini engelleyen kilit
- **PRESERVE_SNAPSHOT**: workspace’in şifreli snapshot’ı + WORM referansı
- **HOLD_PENDING**: cleanup pipeline’da hold kararı beklenen ara state

---

## 2) State Machine
Execution states (ek):
- RUNNING
- COMMITTING
- COMPLETED
- FAILED
- **HOLD_PENDING**
- **PRESERVED**
- CLEANED

Kurallar:
- HOLD flag set edilirse: terminale giderken CLEANED yerine HOLD_PENDING
- Snapshot tamamlanınca: PRESERVED
- Legal hold kaldırılınca: cleanup job → CLEANED

---

## 3) Preservation Akışı
1) Trigger:
   - SecurityEvent (quarantine), incident, müşteri talebi, compliance
2) Backend:
   - execution’a `preserve=true` yazar
3) Runner:
   - cleanup yerine snapshot job başlatır (encrypted)
4) Storage:
   - WORM bucket path: `/forensics/{org}/{project}/{execution}/{attempt}/`
5) Audit:
   - preserve event + snapshot checksum hash-chain’e girer

---

## 4) Erişim Kontrolü
- Yalnız “Security/Compliance” rolü snapshot indirebilir
- Download işlemleri audit edilir
- Snapshot decrypt key KMS’te; time-bound access

---

## 5) Retention
- Default: 30 gün
- Legal hold: manuel kaldırılana kadar
- “Retention expiry + hold” çatışması: hold kazanır

---

## 6) Cleanup ile Çakışma Önleme
- Cleanup job önce `preserve=true` kontrol eder
- HOLD_PENDING → cleanup blok
- Snapshot job idempotent (aynı execution için tekrar çağrılsa bile aynı objeye yazmaz)

---

## Acceptance (P1)
- [ ] HOLD_PENDING & PRESERVED state’leri DB’de
- [ ] WORM path + checksum
- [ ] access RBAC + audit
