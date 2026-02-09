# Migration and Backfill Safety Runbook

## Safety Rules
- Never modify existing Flyway scripts.
- Use forward-fix migrations for corrections.
- Large index operations require `CONCURRENTLY` unless explicitly waived.

## Backfill Procedure
1. Add nullable columns first.
2. Roll out dual-write code.
3. Run idempotent batched backfill with progress tracking.
4. Switch reads to new column.
5. Enforce constraints after validation.

## Incident Handling
- On lock contention, pause backfill and reduce batch size.
- If app latency degrades, stop job and revert read path.
- Record root cause and runbook updates in postmortem artifacts.
