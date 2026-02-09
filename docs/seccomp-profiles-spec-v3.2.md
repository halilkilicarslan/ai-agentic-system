---
doc_id: seccomp-profiles-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/seccomp-profiles-spec-v3.2.md
---
# Seccomp Profiles Spec — v3.2
v3.2 odak: 3-tier profillerin tool inventory ile bağlayıcı hale gelmesi ve CUSTOM governance.

## Profiller
- MINIMAL (file ops)
- PROCESS (build/test)
- NETWORK (scm/remote)

## Governance
- CUSTOM yalnız `custom-seccomp-governance-spec-v3.2.md` ile

## Test
- tool smoke test (profil altında)
- violation metriği + playbook
