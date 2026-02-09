---
doc_id: queue-dlq-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/queue-dlq-spec-v3.2.md
---
# Queue + DLQ Specification — v3.2
v3.2 odak: **schema_versioned envelope**, compat matrisi ve release ordering uyumu.

## 0) v3.2 Delta
- Kafka envelope zorunlu (schema_version/message_type/signature/kid)
- Consumer accept vN ve vN-1 (min 1 geriye uyum)
- Release ordering: consumer önce, producer sonra
- DLQ re-drive yalnız “safe retry class”

---

## 1) Manual Commit Ordering (P0)
Commit yalnız:
1) intent signature verify
2) DB’de attempt atomik kayıt sonrası

Workspace prepare sonradır; başarısızsa retry sınıfına göre.

---

## 2) Expiration
produced_at + ttl_ms → EXPIRED_INTENT (karar consumer’dadır)

---

## 3) Security
Kafka TLS + auth + ACL: `kafka-security-spec-v3.2.md`.
