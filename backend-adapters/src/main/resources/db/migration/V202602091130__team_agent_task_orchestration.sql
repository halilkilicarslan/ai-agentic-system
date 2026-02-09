-- SECURITY_REVIEW_REQUIRED: new tenant-bound policy surface for team/agent/task orchestration
BEGIN;

create table if not exists teams (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    project_id uuid not null,
    name text not null,
    default_mode text not null,
    risk_level text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists model_profiles (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    name text not null,
    provider text not null,
    model text not null,
    created_at timestamptz not null default now(),
    unique (org_id, name)
);

create table if not exists policy_profiles (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    name text not null,
    tool_allowlist jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now(),
    unique (org_id, name)
);

create table if not exists budget_profiles (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    name text not null,
    max_prompt_tokens bigint not null default 0,
    max_completion_tokens bigint not null default 0,
    max_cost_micros bigint not null default 0,
    created_at timestamptz not null default now(),
    unique (org_id, name)
);

create table if not exists agents (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    team_id uuid not null references teams(id) on delete cascade,
    name text not null,
    agent_type text not null,
    model_profile text not null,
    policy_profile text,
    budget_profile text,
    tool_allowlist jsonb not null default '[]'::jsonb,
    active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists team_role_bindings (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    team_id uuid not null references teams(id) on delete cascade,
    role text not null,
    primary_agent_id uuid references agents(id),
    secondary_agent_id uuid references agents(id),
    updated_by text not null,
    updated_at timestamptz not null default now(),
    unique (team_id, role)
);

create table if not exists role_policy_overrides (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    team_id uuid not null references teams(id) on delete cascade,
    role text not null,
    policy_profile text not null,
    updated_at timestamptz not null default now(),
    unique (team_id, role)
);

create table if not exists tasks (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    project_id uuid not null,
    team_id uuid not null references teams(id) on delete cascade,
    title text not null,
    description text,
    mode text not null,
    status text not null,
    risk_level text not null,
    requires_approval boolean not null default false,
    assignee_agent_id uuid references agents(id),
    created_by text not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists task_labels (
    id bigserial primary key,
    org_id uuid not null,
    task_id uuid not null references tasks(id) on delete cascade,
    label text not null,
    created_at timestamptz not null default now(),
    unique (task_id, label)
);

create table if not exists execution_plans (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    task_id uuid not null unique references tasks(id) on delete cascade,
    plan_version bigint not null,
    routing_mode text not null,
    created_at timestamptz not null default now()
);

create table if not exists plan_steps (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    plan_id uuid not null references execution_plans(id) on delete cascade,
    step_no int not null,
    title text not null,
    role text not null,
    assigned_agent_id uuid references agents(id),
    status text not null,
    metadata jsonb,
    created_at timestamptz not null default now(),
    unique (plan_id, step_no)
);

create table if not exists routing_rule_sets (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    team_id uuid not null references teams(id) on delete cascade,
    version_hash text not null,
    created_by text not null,
    created_at timestamptz not null default now(),
    unique (team_id, version_hash)
);

create table if not exists routing_rules (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    set_id uuid not null references routing_rule_sets(id) on delete cascade,
    step_pattern text not null,
    role text not null,
    priority int not null default 0,
    created_at timestamptz not null default now()
);

create table if not exists task_events (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    task_id uuid not null references tasks(id) on delete cascade,
    event_type text not null,
    status text,
    payload jsonb,
    created_at timestamptz not null default now()
);

create table if not exists execution_events (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    execution_id uuid not null references executions(id) on delete cascade,
    event_type text not null,
    payload jsonb,
    created_at timestamptz not null default now()
);

create table if not exists approval_decisions (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    task_id uuid not null references tasks(id) on delete cascade,
    approved boolean not null,
    reviewer text not null,
    reason text,
    created_at timestamptz not null default now()
);

create table if not exists policy_binding_audit (
    id uuid primary key default gen_random_uuid(),
    org_id uuid not null,
    task_id uuid references tasks(id) on delete set null,
    step_no int not null,
    effective_model text not null,
    effective_budget bigint not null,
    tool_allowlist jsonb not null default '[]'::jsonb,
    created_at timestamptz not null default now()
);

alter table teams enable row level security;
alter table model_profiles enable row level security;
alter table policy_profiles enable row level security;
alter table budget_profiles enable row level security;
alter table agents enable row level security;
alter table team_role_bindings enable row level security;
alter table role_policy_overrides enable row level security;
alter table tasks enable row level security;
alter table task_labels enable row level security;
alter table execution_plans enable row level security;
alter table plan_steps enable row level security;
alter table routing_rule_sets enable row level security;
alter table routing_rules enable row level security;
alter table task_events enable row level security;
alter table execution_events enable row level security;
alter table approval_decisions enable row level security;
alter table policy_binding_audit enable row level security;

create policy teams_isolation on teams
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy model_profiles_isolation on model_profiles
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy policy_profiles_isolation on policy_profiles
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy budget_profiles_isolation on budget_profiles
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy agents_isolation on agents
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy team_role_bindings_isolation on team_role_bindings
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy role_policy_overrides_isolation on role_policy_overrides
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy tasks_isolation on tasks
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy task_labels_isolation on task_labels
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy execution_plans_isolation on execution_plans
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy plan_steps_isolation on plan_steps
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy routing_rule_sets_isolation on routing_rule_sets
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy routing_rules_isolation on routing_rules
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy task_events_isolation on task_events
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy execution_events_isolation on execution_events
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy approval_decisions_isolation on approval_decisions
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

create policy policy_binding_audit_isolation on policy_binding_audit
    using (org_id = app.current_org_id())
    with check (org_id = app.current_org_id());

COMMIT;
