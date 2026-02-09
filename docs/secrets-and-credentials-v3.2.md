---
doc_id: secrets-and-credentials
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/secrets-and-credentials-v3.2.md
---
# Secrets & Credentials — v3.2
v3.2 odak: refresh abuse guard sayısallaştırması ve revoke SLA ile blast radius kontrolü; ayrıca versioned rollout dönemlerinde token audience binding.

## 0) v3.2 Delta
- Refresh abuse guards: 6/hour/attempt, cooldown 30s
- revoke SLA p95 < 30s
- audience binding (aud=backend/tool) zorunlu

---

## 1) Ephemeral Token Lifecycle
- estimated duration + buffer ile TTL
- long-running refresh (TTL/2)
- async revoke (success/fail)

---

## 2) Audit
- secret_access_log (execution_id, token_id, accessed_at, revoked_at)
