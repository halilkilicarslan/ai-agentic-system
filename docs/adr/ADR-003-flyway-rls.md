# ADR-003: Flyway and RLS by Default

## Status
Accepted

## Context
Tenant isolation and migration safety are non-negotiable for backend v3.2.

## Decision
Use Flyway immutable migrations and enable PostgreSQL RLS on tenant-bound tables.
`app.current_org_id` setting is used for policy evaluation.

## Consequences
- Strong isolation baseline.
- Requires tenant context propagation on requests and jobs.
- Migration lint and review discipline become mandatory.
