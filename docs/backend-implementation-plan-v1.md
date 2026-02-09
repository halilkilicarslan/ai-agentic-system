# Backend Implementation Plan v1

## Objective
Deliver backend v3.2 near-complete baseline with critical v3.3 addenda:
- schema-first GraphQL
- strict PQ policy
- versioned Kafka envelope
- Flyway + RLS
- runner internal API security
- baseline observability and CI gates

## Module Breakdown
- `backend-contracts`: GraphQL SDL and Kafka schemas.
- `backend-domain`: state machine, attempt fence, PQ anti-replay rules.
- `backend-adapters`: DB/Kafka/security adapters and Flyway migrations.
- `backend-app`: Spring Boot runtime, GraphQL, internal APIs, filters.
- `backend-e2e-tests`: Testcontainers validation.

## MVP Runtime Guarantees
- Execution transitions are validated by domain state machine.
- Old attempt results are rejected by monotonic fencing logic.
- Unknown PQ hashes are rejected when PQ enforcement is enabled.
- Kafka envelopes require schema version, TTL, signature, and kid.
- Tenant RLS policy exists on tenant-bound tables.

## Follow-up Implementation Gaps
- Replace in-memory execution service with full JDBC persistence.
- Wire Kafka consumers/producers to real queue workflows.
- Implement production-grade signature verification (KMS/PKI).
- Add complete SLO dashboards and alert routing automation.
