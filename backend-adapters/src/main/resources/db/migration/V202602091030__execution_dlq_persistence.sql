-- SECURITY_REVIEW_REQUIRED
-- lint:allow-nonconcurrent-index transactional safety for deterministic rollout

create table if not exists execution_dlq_events (
    id bigserial primary key,
    reason text not null,
    payload jsonb not null,
    created_at timestamptz not null default now(),
    redriven_at timestamptz
);

create index if not exists idx_execution_dlq_events_pending
    on execution_dlq_events(redriven_at, id);
