-- SECURITY_REVIEW_REQUIRED
-- lint:allow-nonconcurrent-index transactional safety for deterministic rollout
-- Adds explicit grace linkage for manifest-hash-only soft-accept behavior.

alter table pq_registry_sets
    add column if not exists grace_previous_set_id uuid references pq_registry_sets(id);

create index if not exists idx_pq_registry_sets_grace_previous
    on pq_registry_sets(grace_previous_set_id);
