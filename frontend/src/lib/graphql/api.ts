import { apolloClient } from '@/lib/graphql/apollo';
import {
  AGENTS_QUERY,
  APPROVE_TASK,
  APPLY_LEGAL_HOLD,
  ASSIGN_TASK,
  ATTEMPTS_QUERY,
  BUDGET_QUERY,
  CANCEL_EXECUTION,
  CREATE_AGENT,
  CREATE_TASK,
  CREATE_TEAM,
  DASHBOARD_QUERY,
  EXECUTION_EVENTS_SUBSCRIPTION,
  EXECUTION_PLAN_QUERY,
  EXECUTION_QUERY,
  EXECUTIONS_QUERY,
  RUN_TASK,
  PQ_STATUS_QUERY,
  PROVIDER_POLICIES_QUERY,
  PUBLISH_PQ_MANIFEST,
  RELEASE_LEGAL_HOLD,
  TASK_EVENTS_SUBSCRIPTION,
  TASK_QUERY,
  TASKS_QUERY,
  TEAMS_QUERY,
  UPDATE_AGENT,
  UPDATE_TEAM,
  SET_PROVIDER_POLICY,
  SUBMIT_EXECUTION,
  SWITCH_PQ_ACTIVE_SET,
  VIEWER_CONTEXT,
} from '@/lib/graphql/operations';

function delay(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

function normalizeErrorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message;
  }
  return String(error ?? 'Unknown GraphQL error');
}

function classifyError(message: string): string {
  const lowered = message.toLowerCase();
  if (lowered.includes('429') || lowered.includes('too many requests') || lowered.includes('rate limit')) {
    return 'RATE_LIMIT';
  }
  if (lowered.includes('unknown persisted query hash') || lowered.includes('unknown hash')) {
    return 'UNKNOWN_HASH';
  }
  if (lowered.includes('401') || lowered.includes('unauthorized')) {
    return 'UNAUTHORIZED';
  }
  if (lowered.includes('403') || lowered.includes('forbidden')) {
    return 'FORBIDDEN';
  }
  return 'GENERIC';
}

async function executeWithPolicy<T>(run: () => Promise<T>, maxRetries = 2): Promise<T> {
  for (let attempt = 0; attempt <= maxRetries; attempt++) {
    try {
      return await run();
    } catch (error) {
      const message = normalizeErrorMessage(error);
      const category = classifyError(message);

      if (category === 'RATE_LIMIT' && attempt < maxRetries) {
        await delay(200 * 2 ** attempt);
        continue;
      }

      if (category === 'UNKNOWN_HASH') {
        throw new Error('Unknown persisted query hash. Regenerate and publish pq-manifest before retry.');
      }
      if (category === 'UNAUTHORIZED') {
        throw new Error('Authentication failed (401). Please log in again.');
      }
      if (category === 'FORBIDDEN') {
        throw new Error('Authorization failed (403). Your role does not allow this operation.');
      }

      throw error;
    }
  }

  throw new Error('Unexpected retry state');
}

function throwIfGraphqlErrors(errors: readonly { message: string }[] | undefined): void {
  if (!errors || errors.length === 0) {
    return;
  }
  const message = errors.map((item) => item.message).join('; ');
  throw new Error(message);
}

export async function fetchViewerContext() {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: VIEWER_CONTEXT });
    throwIfGraphqlErrors(result.errors);
    return result.data?.viewerContext;
  });
}

export async function fetchDashboard(orgId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: DASHBOARD_QUERY, variables: { orgId } });
    throwIfGraphqlErrors(result.errors);
    return result.data;
  });
}

export async function fetchExecutions(filter: Record<string, unknown>, page = 0, size = 20) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: EXECUTIONS_QUERY,
      variables: { filter, page: { page, size } },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.executions;
  });
}

export async function fetchExecution(id: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: EXECUTION_QUERY, variables: { id } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.execution;
  });
}

export async function fetchAttempts(executionId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: ATTEMPTS_QUERY, variables: { executionId } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.attempts ?? [];
  });
}

export async function submitExecution(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: SUBMIT_EXECUTION, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.submitExecution;
  });
}

export async function cancelExecution(executionId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: CANCEL_EXECUTION, variables: { executionId } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.cancelExecution;
  });
}

export async function applyLegalHold(executionId: string, reason: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({
      mutation: APPLY_LEGAL_HOLD,
      variables: { executionId, reason },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.applyLegalHold;
  });
}

export async function releaseLegalHold(executionId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({
      mutation: RELEASE_LEGAL_HOLD,
      variables: { executionId },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.releaseLegalHold;
  });
}

export async function fetchProviderPolicies() {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: PROVIDER_POLICIES_QUERY });
    throwIfGraphqlErrors(result.errors);
    return result.data?.providerPolicies ?? [];
  });
}

export async function setProviderPolicy(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: SET_PROVIDER_POLICY, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.setProviderPolicy;
  });
}

export async function fetchPqStatus() {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: PQ_STATUS_QUERY });
    throwIfGraphqlErrors(result.errors);
    return result.data?.pqRegistryStatus;
  });
}

export async function publishPqManifest(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: PUBLISH_PQ_MANIFEST, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.publishPqManifest;
  });
}

export async function switchPqActiveSet(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: SWITCH_PQ_ACTIVE_SET, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.switchPqActiveSet;
  });
}

export async function fetchBudget(orgId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({ query: BUDGET_QUERY, variables: { orgId } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.budgetStatus;
  });
}

export async function fetchTeams(orgId: string, projectId?: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: TEAMS_QUERY,
      variables: { orgId, projectId: projectId ?? null },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.teams ?? [];
  });
}

export async function createTeam(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: CREATE_TEAM, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.createTeam;
  });
}

export async function updateTeam(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: UPDATE_TEAM, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.updateTeam;
  });
}

export async function fetchAgents(orgId: string, teamId?: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: AGENTS_QUERY,
      variables: { orgId, teamId: teamId ?? null },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.agents ?? [];
  });
}

export async function createAgent(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: CREATE_AGENT, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.createAgent;
  });
}

export async function updateAgent(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: UPDATE_AGENT, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.updateAgent;
  });
}

export async function fetchTasks(filter: Record<string, unknown>, page = { page: 0, size: 50 }) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: TASKS_QUERY,
      variables: { filter, page },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.tasks ?? [];
  });
}

export async function fetchTask(id: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: TASK_QUERY,
      variables: { id },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.task;
  });
}

export async function fetchExecutionPlan(taskId: string) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.query({
      query: EXECUTION_PLAN_QUERY,
      variables: { taskId },
    });
    throwIfGraphqlErrors(result.errors);
    return result.data?.executionPlan;
  });
}

export async function createTask(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: CREATE_TASK, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.createTask;
  });
}

export async function assignTask(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: ASSIGN_TASK, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.assignTask;
  });
}

export async function runTask(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: RUN_TASK, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.runTask;
  });
}

export async function approveTask(input: Record<string, unknown>) {
  return executeWithPolicy(async () => {
    const result = await apolloClient.mutate({ mutation: APPROVE_TASK, variables: { input } });
    throwIfGraphqlErrors(result.errors);
    return result.data?.approveTask;
  });
}

export function subscribeTaskEvents(
  taskId: string,
  onNext: (event: Record<string, unknown>) => void,
  onError?: (error: unknown) => void,
): () => void {
  const subscription = apolloClient
    .subscribe({
      query: TASK_EVENTS_SUBSCRIPTION,
      variables: { taskId },
    })
    .subscribe({
      next: (result) => {
        if (result.errors?.length) {
          onError?.(new Error(result.errors.map((item) => item.message).join('; ')));
          return;
        }
        if (result.data?.taskEvents) {
          onNext(result.data.taskEvents as Record<string, unknown>);
        }
      },
      error: (error) => onError?.(error),
    });

  return () => subscription.unsubscribe();
}

export function subscribeExecutionEvents(
  executionId: string,
  onNext: (event: Record<string, unknown>) => void,
  onError?: (error: unknown) => void,
): () => void {
  const subscription = apolloClient
    .subscribe({
      query: EXECUTION_EVENTS_SUBSCRIPTION,
      variables: { executionId },
    })
    .subscribe({
      next: (result) => {
        if (result.errors?.length) {
          onError?.(new Error(result.errors.map((item) => item.message).join('; ')));
          return;
        }
        if (result.data?.executionEvents) {
          onNext(result.data.executionEvents as Record<string, unknown>);
        }
      },
      error: (error) => onError?.(error),
    });

  return () => subscription.unsubscribe();
}
