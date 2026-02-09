---
doc_id: graphql-schema-task-agent
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-09
source_of_truth: docs/graphql-schema-task-agent-v3.2.md
---

# GraphQL Schema: Task/Team/Agent — v3.2
Bu doküman backend GraphQL API yüzeyini tanımlar. Persisted Queries (PQ) prod’da zorunludur.

---

## 1) Enums
- AgentType: TEAM_LEAD, BACKEND_DEV, FRONTEND_DEV, QA, SECURITY, RELEASE_MANAGER, DOCS
- Role: TEAM_LEAD, BACKEND_DEV, FRONTEND_DEV, QA, SECURITY, RELEASE_MANAGER
- TaskMode: STATIC, DELEGATED, AUTO
- TaskStatus: NEW, PLANNING, IN_PROGRESS, QA_SECURITY, WAITING_APPROVAL, DONE, FAILED
- RiskLevel: LOW, MEDIUM, HIGH

---

## 2) Types (özet)
```graphql
scalar JSON
scalar DateTime

type Agent {
  id: ID!
  name: String!
  agentType: AgentType!
  enabled: Boolean!
  modelProfileId: ID!
  policyProfileId: ID!
  budgetProfileId: ID!
}

type Team {
  id: ID!
  name: String!
  defaultMode: TaskMode!
  bindings: [TeamRoleBinding!]!
}

type TeamRoleBinding {
  id: ID!
  role: Role!
  agent: Agent!
  priority: Int!
  isPrimary: Boolean!
  constraintsJson: JSON
}

type Task {
  id: ID!
  title: String!
  description: String!
  mode: TaskMode!
  risk: RiskLevel!
  status: TaskStatus!
  teamId: ID!
  createdAt: DateTime!
}

type ExecutionPlan {
  id: ID!
  taskId: ID!
  planVersion: String!
  steps: [PlanStep!]!
}

type PlanStep {
  id: ID!
  role: Role!
  agentId: ID!
  stepType: String!
  policyProfileId: ID!
  budgetProfileId: ID!
}
```

---

## 3) Mutations (önerilen)
### 3.1 Team/Agent
```graphql
input CreateTeamInput { name: String!, defaultMode: TaskMode! }
type Mutation {
  createTeam(projectId: ID!, input: CreateTeamInput!): Team!
  updateTeam(teamId: ID!, input: CreateTeamInput!): Team!
  setTeamRoleBinding(teamId: ID!, role: Role!, agentId: ID!, priority: Int!, isPrimary: Boolean!, constraintsJson: JSON): TeamRoleBinding!
  createAgent(projectId: ID!, name: String!, agentType: AgentType!, modelProfileId: ID!, policyProfileId: ID!, budgetProfileId: ID!): Agent!
  updateAgent(agentId: ID!, enabled: Boolean, modelProfileId: ID, policyProfileId: ID, budgetProfileId: ID): Agent!
}
```

### 3.2 Task
```graphql
input CreateTaskInput {
  title: String!
  description: String!
  mode: TaskMode!
  risk: RiskLevel!
  labels: [String!]
  teamId: ID!
  repoPathsHint: [String!]
  requiresApproval: Boolean
}
type Mutation {
  createTask(projectId: ID!, input: CreateTaskInput!): Task!
  assignTask(taskId: ID!, modeOverride: TaskMode): ExecutionPlan!
  runTask(taskId: ID!): ID! # executionId
  approveTask(taskId: ID!, decision: String!, comment: String): Task!
}
```

---

## 4) Queries
```graphql
type Query {
  teams(projectId: ID!): [Team!]!
  agents(projectId: ID!): [Agent!]!
  tasks(projectId: ID!, status: TaskStatus): [Task!]!
  task(taskId: ID!): Task!
  executionPlan(taskId: ID!): ExecutionPlan
}
```

---

## 5) Subscriptions
```graphql
type Subscription {
  taskEvents(taskId: ID!): JSON!
  executionEvents(executionId: ID!): JSON!
}
```

---

## 6) Server-side Enforcements (P0)
- RLS enforced
- PQ required in prod
- query complexity + depth limit
- mutation rate limiting (per user/org)
- audit events for create/assign/run/approve
