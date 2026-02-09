# PQ Incident Response Runbook

## Symptoms
- `pq_unknown_hash_count` spikes
- GraphQL clients receive unknown hash errors

## Immediate Actions
1. Check active PQ set and current build id.
2. Confirm deployment order (backend/client mismatch).
3. If needed, switch to known-good active set.
4. Use rollback authorization path for non-monotonic rollback.

## Validation
- Unknown hash error rate returns to baseline.
- No arbitrary query execution is permitted.
- Grace mode status is visible and time-bounded.
