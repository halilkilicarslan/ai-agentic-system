import { describe, expect, it } from 'vitest';
import { gql } from '@apollo/client/core';
import { buildGraphqlHeaders, operationType } from '@/lib/graphql/apollo';

describe('apollo headers', () => {
  it('builds required graphql headers', async () => {
    const query = gql`
      query ViewerContext {
        viewerContext {
          userId
        }
      }
    `;

    const headers = await buildGraphqlHeaders({
      query,
      operationName: 'ViewerContext',
      previousHeaders: { 'x-custom': '1' },
      correlationId: 'corr-1',
      session: {
        token: 'token-1',
        userId: 'user-1',
        orgId: 'org-1',
        roles: ['VIEWER'],
        locale: 'tr',
        provider: 'dev-jwt',
      },
    });

    expect(headers.Authorization).toBe('Bearer token-1');
    expect(headers['X-Org-Id']).toBe('org-1');
    expect(headers['X-User-Id']).toBe('user-1');
    expect(headers['X-GraphQL-Operation-Type']).toBe('query');
    expect(headers['X-Correlation-Id']).toBe('corr-1');
    expect(headers['x-custom']).toBe('1');
  });

  it('detects operation type for mutation', () => {
    const mutation = gql`
      mutation CancelExecution($executionId: ID!) {
        cancelExecution(executionId: $executionId) {
          id
        }
      }
    `;

    expect(operationType(mutation)).toBe('mutation');
  });
});
