import {
  ApolloClient,
  HttpLink,
  InMemoryCache,
  from,
  NormalizedCacheObject,
  split,
} from '@apollo/client/core';
import { GraphQLWsLink } from '@apollo/client/link/subscriptions';
import { onError } from '@apollo/client/link/error';
import { setContext } from '@apollo/client/link/context';
import { getMainDefinition } from '@apollo/client/utilities';
import type { DocumentNode } from 'graphql';
import { print } from 'graphql/language/printer';
import { createClient } from 'graphql-ws';
import { sha256Hex } from '@/lib/graphql/pq';
import { addDiagnostic } from '@/lib/diagnostics/diagnostics';
import type { AuthSession } from '@/lib/auth/types';

const STORAGE_KEY = 'agentic-session';

function readSession(): AuthSession | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }
    return JSON.parse(raw) as AuthSession;
  } catch {
    return null;
  }
}

function createCorrelationId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `corr-${Date.now()}-${Math.floor(Math.random() * 1000)}`;
}

export function operationType(query: DocumentNode): 'query' | 'mutation' {
  const definition = getMainDefinition(query);
  if (definition.kind === 'OperationDefinition' && definition.operation === 'mutation') {
    return 'mutation';
  }
  return 'query';
}

export async function buildGraphqlHeaders(input: {
  query: DocumentNode;
  operationName?: string;
  previousHeaders?: Record<string, string>;
  session?: AuthSession | null;
  correlationId?: string;
}): Promise<Record<string, string>> {
  const session = input.session ?? readSession();
  const correlationId = input.correlationId ?? createCorrelationId();

  const printed = print(input.query);
  const pqRequired =
    import.meta.env.VITE_REQUIRE_PQ === 'true' || ['staging', 'prod'].includes(import.meta.env.MODE);
  const hash = pqRequired ? await sha256Hex(`${input.operationName ?? 'Anonymous'}:${printed}`) : '';

  const headers: Record<string, string> = {
    ...(input.previousHeaders ?? {}),
    'X-Org-Id': session?.orgId ?? '',
    'X-User-Id': session?.userId ?? '',
    'X-GraphQL-Operation-Type': operationType(input.query),
    'X-Correlation-Id': correlationId,
  };

  if (session?.token) {
    headers.Authorization = `Bearer ${session.token}`;
  }
  if (pqRequired) {
    headers['X-PQ-Hash'] = hash;
  }

  return headers;
}

let latestCorrelationId = '';
export function getLatestCorrelationId(): string {
  return latestCorrelationId;
}

const authLink = setContext(async (request, previousContext) => {
  latestCorrelationId = createCorrelationId();
  const headers = await buildGraphqlHeaders({
    query: request.query,
    operationName: request.operationName,
    previousHeaders: (previousContext.headers ?? {}) as Record<string, string>,
    correlationId: latestCorrelationId,
  });
  return { headers };
});

const errorLink = onError((ctx) => {
  const graphQLErrors = ctx.graphQLErrors ?? [];
  const networkError = ctx.networkError;

  graphQLErrors.forEach((error) => {
    addDiagnostic({
      timestamp: new Date().toISOString(),
      level: 'error',
      message: `GraphQL error: ${error.message}`,
      correlationId: latestCorrelationId,
      context: {
        category: 'graphql',
      },
    });
  });

  if (networkError) {
    const networkMessage = String(networkError.message ?? 'network_error');
    const lowered = networkMessage.toLowerCase();
    const category = lowered.includes('429')
      ? 'rate_limit'
      : lowered.includes('401')
      ? 'unauthorized'
      : lowered.includes('403')
      ? 'forbidden'
      : lowered.includes('unknown persisted query hash') || lowered.includes('unknown hash')
      ? 'unknown_hash'
      : 'network';

    addDiagnostic({
      timestamp: new Date().toISOString(),
      level: category === 'network' ? 'warn' : 'error',
      message: `Network error: ${networkMessage}`,
      correlationId: latestCorrelationId,
      context: {
        category,
      },
    });
  }
});

const httpLink = new HttpLink({
  uri: '/graphql',
  fetch,
});

export const apolloClient: ApolloClient<NormalizedCacheObject> = new ApolloClient({
  link: from([
    errorLink,
    authLink,
    typeof window !== 'undefined'
      ? split(
          ({ query }) => {
            const definition = getMainDefinition(query);
            return definition.kind === 'OperationDefinition' && definition.operation === 'subscription';
          },
          new GraphQLWsLink(
            createClient({
              url: `${window.location.protocol === 'https:' ? 'wss' : 'ws'}://${window.location.host}/graphql`,
              connectionParams: () => {
                const session = readSession();
                return {
                  Authorization: session?.token ? `Bearer ${session.token}` : '',
                  'X-Org-Id': session?.orgId ?? '',
                  'X-User-Id': session?.userId ?? '',
                };
              },
            }),
          ),
          httpLink,
        )
      : httpLink,
  ]),
  cache: new InMemoryCache(),
  defaultOptions: {
    query: {
      fetchPolicy: 'network-only',
      errorPolicy: 'all',
    },
    mutate: {
      errorPolicy: 'all',
    },
  },
});
