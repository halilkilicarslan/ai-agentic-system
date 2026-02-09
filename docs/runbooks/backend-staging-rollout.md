# Backend Staging Rollout Runbook

Ref checklist: `/Users/iamhk/development/personal/agentic-system/docs/runbooks/release-readiness-checklist.md`

## Preconditions
- CI build, contract, integration, and security workflows are green.
- Staging secrets are updated.

## Steps
1. Apply DB migration in staging.
2. Deploy backend image to staging namespace.
3. Verify `/actuator/health/readiness`.
4. Run GraphQL smoke checks with PQ headers.
5. Verify Kafka and Redis connectivity metrics.
6. Confirm no unknown hash spikes.

## Rollback
1. Roll back deployment image tag.
2. Restore previous PQ active set if needed.
3. Keep DB on forward-fix path unless emergency policy says otherwise.
