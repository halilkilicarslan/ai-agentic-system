---
doc_id: sandbox-baseline-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/sandbox-baseline-spec-v3.2.md
---
# Sandbox Baseline Spec — v3.2
v3.2 odak: **policy rollout mismatch** ve **custom seccomp governance** ile “arka kapı” riskini kapatmak; ayrıca legal hold ile cleanup doğrulamasını uyumlu hale getirmek.

## 0) v3.2 Delta
- CUSTOM seccomp governance (approval + canary + violation playbook)
- Drift detection event-driven + rollout mismatch sınıfları
- Cleanup verification ↔ preserve snapshot uyumu

---

## 1) Seccomp Profiles
- MINIMAL / PROCESS / NETWORK
- CUSTOM(name) yalnız governance ile
Ref: `seccomp-profiles-spec-v3.2.md` ve `custom-seccomp-governance-spec-v3.2.md`.

---

## 2) Drift Detection
- seccomp violation → SecurityEvent
- auditd policy changes → SecurityEvent
- mismatch types:
  - POLICY_ROLLOUT_MISMATCH
  - UNEXPECTED_EGRESS_RULES

---

## 3) Cleanup vs Preserve
- preserve flag → encrypted snapshot + WORM ref
- cleanup job preserve check yapmadan silmez
Ref: `legal-hold-forensics-lifecycle-spec-v3.2.md`.
