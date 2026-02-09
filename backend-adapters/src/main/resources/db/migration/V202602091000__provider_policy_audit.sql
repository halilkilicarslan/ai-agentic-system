-- SECURITY_REVIEW_REQUIRED
-- lint:allow-nonconcurrent-index transactional safety for deterministic rollout

create table if not exists provider_policy_audit (
    id bigserial primary key,
    provider text not null,
    allowed boolean not null,
    status text not null,
    reason text,
    updated_by text not null,
    created_at timestamptz not null default now()
);

create index if not exists idx_provider_policy_audit_provider_created
    on provider_policy_audit(provider, created_at desc);
