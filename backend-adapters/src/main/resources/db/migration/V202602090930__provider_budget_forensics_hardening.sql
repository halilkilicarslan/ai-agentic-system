-- SECURITY_REVIEW_REQUIRED
-- lint:allow-nonconcurrent-index transactional safety for deterministic rollout

create unique index if not exists uq_preserved_snapshots_execution_checksum
    on preserved_snapshots(execution_id, checksum);

create index if not exists idx_provider_policies_updated_at
    on provider_policies(updated_at desc);

create index if not exists idx_provider_health_updated_at
    on provider_health(updated_at desc);

create index if not exists idx_budget_reservations_org_expires
    on budget_reservations(org_id, expires_at desc);

create index if not exists idx_usage_adjustments_org_created
    on usage_adjustments(org_id, created_at desc);

