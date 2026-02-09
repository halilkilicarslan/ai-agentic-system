import { gql } from '@apollo/client/core';

export const VIEWER_CONTEXT = gql`
  query ViewerContext {
    viewerContext {
      userId
      orgId
      roles
      locale
    }
  }
`;

export const DASHBOARD_QUERY = gql`
  query Dashboard($orgId: ID!) {
    pqRegistryStatus {
      activeSetId
      activeBuildId
      graceEnabled
      graceUntil
    }
    providerHealth {
      provider
      status
      updatedAt
    }
    budgetStatus(orgId: $orgId) {
      orgId
      mode
      maxConcurrentExecutions
      maxReservationRps
      activeReservations
    }
  }
`;

export const EXECUTIONS_QUERY = gql`
  query Executions($filter: ExecutionFilter, $page: PageInput!) {
    executions(filter: $filter, page: $page) {
      items {
        id
        orgId
        projectId
        state
        attemptFence
        createdAt
        updatedAt
      }
      pageInfo {
        page
        size
        total
      }
    }
  }
`;

export const EXECUTION_QUERY = gql`
  query Execution($id: ID!) {
    execution(id: $id) {
      id
      orgId
      projectId
      state
      attemptFence
      createdAt
      updatedAt
    }
  }
`;

export const ATTEMPTS_QUERY = gql`
  query Attempts($executionId: ID!) {
    attempts(executionId: $executionId) {
      id
      executionId
      attemptNo
      attemptFence
      state
      createdAt
    }
  }
`;

export const PROVIDER_POLICIES_QUERY = gql`
  query ProviderPolicies {
    providerPolicies {
      provider
      allowed
      status
      updatedAt
    }
  }
`;

export const PQ_STATUS_QUERY = gql`
  query PqStatus {
    pqRegistryStatus {
      activeSetId
      activeBuildId
      graceEnabled
      graceUntil
    }
  }
`;

export const BUDGET_QUERY = gql`
  query BudgetStatus($orgId: ID!) {
    budgetStatus(orgId: $orgId) {
      orgId
      mode
      maxConcurrentExecutions
      maxReservationRps
      activeReservations
    }
  }
`;

export const TEAMS_QUERY = gql`
  query Teams($orgId: ID!, $projectId: ID) {
    teams(orgId: $orgId, projectId: $projectId) {
      id
      orgId
      projectId
      name
      defaultMode
      riskLevel
      createdAt
      updatedAt
    }
  }
`;

export const AGENTS_QUERY = gql`
  query Agents($orgId: ID!, $teamId: ID) {
    agents(orgId: $orgId, teamId: $teamId) {
      id
      orgId
      teamId
      name
      agentType
      modelProfile
      toolAllowlist
      active
      createdAt
      updatedAt
    }
  }
`;

export const TASKS_QUERY = gql`
  query Tasks($filter: TaskFilter, $page: PageInput) {
    tasks(filter: $filter, page: $page) {
      id
      orgId
      projectId
      teamId
      title
      description
      mode
      status
      riskLevel
      requiresApproval
      assigneeAgentId
      createdBy
      createdAt
      updatedAt
    }
  }
`;

export const TASK_QUERY = gql`
  query Task($id: ID!) {
    task(id: $id) {
      id
      orgId
      projectId
      teamId
      title
      description
      mode
      status
      riskLevel
      requiresApproval
      assigneeAgentId
      createdBy
      createdAt
      updatedAt
    }
  }
`;

export const EXECUTION_PLAN_QUERY = gql`
  query ExecutionPlan($taskId: ID!) {
    executionPlan(taskId: $taskId) {
      id
      taskId
      planVersion
      routingMode
      createdAt
      steps {
        id
        stepNo
        title
        role
        assignedAgentId
        status
        metadata
      }
    }
  }
`;

export const SUBMIT_EXECUTION = gql`
  mutation SubmitExecution($input: SubmitExecutionInput!) {
    submitExecution(input: $input) {
      id
      orgId
      projectId
      state
      attemptFence
      createdAt
      updatedAt
    }
  }
`;

export const CANCEL_EXECUTION = gql`
  mutation CancelExecution($executionId: ID!) {
    cancelExecution(executionId: $executionId) {
      id
      state
      updatedAt
    }
  }
`;

export const APPLY_LEGAL_HOLD = gql`
  mutation ApplyLegalHold($executionId: ID!, $reason: String!) {
    applyLegalHold(executionId: $executionId, reason: $reason) {
      id
      state
      updatedAt
    }
  }
`;

export const RELEASE_LEGAL_HOLD = gql`
  mutation ReleaseLegalHold($executionId: ID!) {
    releaseLegalHold(executionId: $executionId) {
      id
      state
      updatedAt
    }
  }
`;

export const SET_PROVIDER_POLICY = gql`
  mutation SetProviderPolicy($input: SetProviderPolicyInput!) {
    setProviderPolicy(input: $input) {
      provider
      status
      updatedAt
    }
  }
`;

export const PUBLISH_PQ_MANIFEST = gql`
  mutation PublishPqManifest($input: PublishPqManifestInput!) {
    publishPqManifest(input: $input) {
      activeSetId
      activeBuildId
      graceEnabled
      graceUntil
    }
  }
`;

export const SWITCH_PQ_ACTIVE_SET = gql`
  mutation SwitchPqActiveSet($input: SwitchPqActiveSetInput!) {
    switchPqActiveSet(input: $input) {
      activeSetId
      activeBuildId
      graceEnabled
      graceUntil
    }
  }
`;

export const CREATE_TEAM = gql`
  mutation CreateTeam($input: CreateTeamInput!) {
    createTeam(input: $input) {
      id
      orgId
      projectId
      name
      defaultMode
      riskLevel
      createdAt
      updatedAt
    }
  }
`;

export const UPDATE_TEAM = gql`
  mutation UpdateTeam($input: UpdateTeamInput!) {
    updateTeam(input: $input) {
      id
      orgId
      projectId
      name
      defaultMode
      riskLevel
      createdAt
      updatedAt
    }
  }
`;

export const CREATE_AGENT = gql`
  mutation CreateAgent($input: CreateAgentInput!) {
    createAgent(input: $input) {
      id
      orgId
      teamId
      name
      agentType
      modelProfile
      toolAllowlist
      active
      createdAt
      updatedAt
    }
  }
`;

export const UPDATE_AGENT = gql`
  mutation UpdateAgent($input: UpdateAgentInput!) {
    updateAgent(input: $input) {
      id
      orgId
      teamId
      name
      agentType
      modelProfile
      toolAllowlist
      active
      createdAt
      updatedAt
    }
  }
`;

export const CREATE_TASK = gql`
  mutation CreateTask($input: CreateTaskInput!) {
    createTask(input: $input) {
      id
      status
      title
      teamId
      requiresApproval
      riskLevel
      mode
      createdAt
    }
  }
`;

export const ASSIGN_TASK = gql`
  mutation AssignTask($input: AssignTaskInput!) {
    assignTask(input: $input) {
      id
      status
      assigneeAgentId
      updatedAt
    }
  }
`;

export const RUN_TASK = gql`
  mutation RunTask($input: RunTaskInput!) {
    runTask(input: $input) {
      id
      status
      updatedAt
    }
  }
`;

export const APPROVE_TASK = gql`
  mutation ApproveTask($input: ApproveTaskInput!) {
    approveTask(input: $input) {
      id
      status
      updatedAt
    }
  }
`;

export const TASK_EVENTS_SUBSCRIPTION = gql`
  subscription TaskEvents($taskId: ID!) {
    taskEvents(taskId: $taskId) {
      id
      taskId
      eventType
      status
      payload
      createdAt
    }
  }
`;

export const EXECUTION_EVENTS_SUBSCRIPTION = gql`
  subscription ExecutionEvents($executionId: ID!) {
    executionEvents(executionId: $executionId) {
      id
      executionId
      eventType
      payload
      createdAt
    }
  }
`;
