---
doc_id: kafka-security-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/kafka-security-spec-v3.2.md
---
# Kafka Security Spec — v3.2
v3.2 odak: schema/versioning ve envelope imzalama ile uyumlu Kafka güvenlik çerçevesi.

## 1) Transport
- TLS in transit zorunlu

## 2) Auth
- SASL/SCRAM veya mTLS (SPIFFE)

## 3) ACL
- backend: PRODUCE execution_intents
- runner: CONSUME execution_intents, PRODUCE DLQ/results
- triage: CONSUME DLQ, PRODUCE re-drive (safe retry only)

## 4) Schema/Envelope
- message signature + kid verify consumer tarafında zorunlu
- schema_version compat check

Ref: `schema-evolution-versioning-spec-v3.2.md`.
