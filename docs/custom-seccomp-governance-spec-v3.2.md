---
doc_id: custom-seccomp-governance-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/custom-seccomp-governance-spec-v3.2.md
---
# Custom Seccomp Governance — v3.2
Amaç: v3.1’deki `CUSTOM(name)` profilinin “arka kapı”ya dönüşmesini engellemek.

---

## 1) Politika
- CUSTOM profil yalnız:
  - tool inventory’de gerekçeli açıklama
  - security review onayı
  - smoke test + seccomp violation budget (0 tolerans)
- CUSTOM profiller “deny-by-default” kalır; yalnız gerekli syscall eklenir.

---

## 2) Approval Workflow
1) PR: custom profile diff + tool mapping
2) Otomatik test: tool smoke test (profile altında)
3) Manual security review (2 onay)
4) Canary: %10 runner pool
5) Prod rollout

---

## 3) Runtime Enforce
- Tool → required seccomp profile mapping zorunlu
- Plugin izinleri de aynı pipeline’dan geçer
- Violation:
  - execution abort
  - tool quarantine (temporary disable)
  - SecurityEvent + audit

---

## Acceptance (P1)
- [ ] Custom profile onay checklist’i
- [ ] Canary rollout
- [ ] Violation playbook
