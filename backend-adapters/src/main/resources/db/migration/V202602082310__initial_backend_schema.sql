-- lint:allow-nonconcurrent-index initial bootstrap migration
create extension if not exists pgcrypto;
create schema if not exists app;

create or replace function app.current_org_id()
returns uuid
language sql
stable
as $$
    select nullif(current_setting('app.current_org_id', true), '')::uuid
$$;

create table if not exists executions (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    project_id uuid not null,
    state text not null,
    attempt_fence bigint not null default 1,
    preserve boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists execution_attempts (
    id uuid primary key default gen_random_uuid(),
    execution_id uuid not null references executions(id) on delete cascade,
    org_id uuid not null,
    attempt_no int not null,
    attempt_fence bigint not null,
    state text not null,
    created_at timestamptz not null default now(),
    unique (execution_id, attempt_no),
    unique (execution_id, attempt_fence)
);

create table if not exists execution_state_events (
    id bigserial primary key,
    execution_id uuid not null references executions(id) on delete cascade,
    from_state text,
    to_state text not null,
    reason text,
    actor text,
    created_at timestamptz not null default now()
);

create table if not exists pq_registry_sets (
    id uuid primary key,
    build_id bigint not null unique,
    schema_version text not null,
    signature text not null,
    kid text not null,
    generated_at timestamptz not null,
    is_active boolean not null default false,
    grace_until timestamptz,
    created_by text not null,
    created_at timestamptz not null default now()
);

create table if not exists pq_registry_queries (
    id bigserial primary key,
    set_id uuid not null references pq_registry_sets(id) on delete cascade,
    query_name text not null,
    query_hash text not null,
    operation_type text not null,
    unique (set_id, query_hash)
);

create table if not exists pq_registry_audit (
    id bigserial primary key,
    action text not null,
    set_id uuid,
    actor text not null,
    details text,
    created_at timestamptz not null default now()
);

create table if not exists provider_policies (
    provider text primary key,
    allowed boolean not null,
    status text not null,
    updated_by text not null,
    updated_at timestamptz not null default now()
);

create table if not exists provider_health (
    provider text primary key,
    status text not null,
    reason text,
    updated_at timestamptz not null default now()
);

create table if not exists budget_reservations (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    execution_id uuid not null references executions(id) on delete cascade,
    token_budget bigint not null,
    expires_at timestamptz not null,
    created_at timestamptz not null default now(),
    unique (execution_id)
);

create table if not exists usage_ledger (
    id bigserial primary key,
    org_id uuid not null,
    execution_id uuid not null references executions(id) on delete cascade,
    provider text not null,
    prompt_tokens bigint not null default 0,
    completion_tokens bigint not null default 0,
    cost_micros bigint not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists usage_adjustments (
    id bigserial primary key,
    org_id uuid not null,
    execution_id uuid,
    adjustment_type text not null,
    reason_code text not null,
    amount_micros bigint not null,
    created_at timestamptz not null default now()
);

create table if not exists audit_key_registry (
    kid text primary key,
    status text not null,
    public_key text not null,
    created_at timestamptz not null default now(),
    retired_at timestamptz
);

create table if not exists audit_chain_events (
    id bigserial primary key,
    execution_id uuid not null references executions(id) on delete cascade,
    org_id uuid not null,
    event_type text not null,
    hash text not null,
    prev_hash text,
    signature text not null,
    kid text not null,
    created_at timestamptz not null default now()
);

create table if not exists legal_holds (
    id bigserial primary key,
    execution_id uuid not null unique references executions(id) on delete cascade,
    org_id uuid not null,
    reason text not null,
    status text not null,
    created_by text not null,
    created_at timestamptz not null default now(),
    released_at timestamptz
);

create table if not exists preserved_snapshots (
    id bigserial primary key,
    execution_id uuid not null references executions(id) on delete cascade,
    org_id uuid not null,
    worm_path text not null,
    checksum text not null,
    status text not null,
    created_at timestamptz not null default now()
);

create table if not exists secret_access_log (
    id bigserial primary key,
    execution_id uuid not null references executions(id) on delete cascade,
    token_id text not null,
    accessed_at timestamptz not null,
    revoked_at timestamptz
);

create table if not exists outbox_events (
    id bigserial primary key,
    aggregate_type text not null,
    aggregate_id text not null,
    event_type text not null,
    payload jsonb not null,
    created_at timestamptz not null default now(),
    published_at timestamptz,
    publish_attempts int not null default 0
);

create index if not exists idx_executions_org_state on executions(org_id, state);
create index if not exists idx_execution_attempts_execution on execution_attempts(execution_id, attempt_no);
create index if not exists idx_pq_registry_sets_active on pq_registry_sets(is_active);
create index if not exists idx_usage_ledger_org_created on usage_ledger(org_id, created_at);
create index if not exists idx_outbox_events_unpublished on outbox_events(published_at) where published_at is null;

alter table executions enable row level security;
alter table execution_attempts enable row level security;
alter table budget_reservations enable row level security;
alter table usage_ledger enable row level security;
alter table usage_adjustments enable row level security;

create policy executions_isolation on executions
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy execution_attempts_isolation on execution_attempts
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy budget_reservations_isolation on budget_reservations
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy usage_ledger_isolation on usage_ledger
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy usage_adjustments_isolation on usage_adjustments
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());
