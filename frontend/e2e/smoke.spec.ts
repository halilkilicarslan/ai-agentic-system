import { expect, test } from '@playwright/test';

test('login screen loads', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('heading', { name: /Login|Giriş/ })).toBeVisible();
});

test('viewer sees read-only navigation and graphql headers are attached', async ({ page }) => {
  let headerChecked = false;

  await page.addInitScript(() => {
    localStorage.setItem(
      'agentic-session',
      JSON.stringify({
        token: 'token-viewer',
        userId: 'user-viewer',
        orgId: 'org-viewer',
        roles: ['VIEWER'],
        locale: 'en',
        provider: 'dev-jwt',
      }),
    );
    localStorage.setItem('agentic-locale', 'en');
  });

  await page.route('**/graphql', async (route) => {
    const payload = route.request().postDataJSON() as { query?: string; operationName?: string };
    const query = payload.query ?? '';
    const headers = route.request().headers();

    expect(headers['x-org-id']).toBe('org-viewer');
    expect(headers['x-user-id']).toBe('user-viewer');
    expect(headers['x-correlation-id']).toBeTruthy();
    expect(headers['x-graphql-operation-type']).toBe('query');
    expect(headers.authorization).toBe('Bearer token-viewer');
    headerChecked = true;

    if (query.includes('query ViewerContext')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          data: {
            viewerContext: {
              userId: 'user-viewer',
              orgId: 'org-viewer',
              roles: ['VIEWER'],
              locale: 'en',
            },
          },
        }),
      });
      return;
    }

    if (query.includes('query Dashboard')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          data: {
            pqRegistryStatus: {
              activeSetId: 'set-1',
              activeBuildId: 4,
              graceEnabled: false,
              graceUntil: null,
            },
            providerHealth: [{ provider: 'claude', status: 'HEALTHY', updatedAt: new Date().toISOString() }],
            budgetStatus: {
              orgId: 'org-viewer',
              mode: 'NORMAL',
              maxConcurrentExecutions: 10,
              maxReservationRps: 50,
              activeReservations: 1,
            },
          },
        }),
      });
      return;
    }

    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ data: {} }) });
  });

  await page.goto('/dashboard');
  await expect(page.getByRole('heading', { level: 2 })).toContainText('Dashboard');
  await expect(page.getByRole('button', { name: 'PQ Registry' })).toHaveCount(0);
  expect(headerChecked).toBe(true);
});

test('operator can submit and cancel execution from UI', async ({ page }) => {
  const executions: Array<{ id: string; projectId: string; state: string; updatedAt: string }> = [];

  await page.addInitScript(() => {
    localStorage.setItem(
      'agentic-session',
      JSON.stringify({
        token: 'token-operator',
        userId: 'user-operator',
        orgId: 'org-operator',
        roles: ['OPERATOR'],
        locale: 'en',
        provider: 'dev-jwt',
      }),
    );
    localStorage.setItem('agentic-locale', 'en');
  });

  await page.route('**/graphql', async (route) => {
    const payload = route.request().postDataJSON() as {
      query?: string;
      operationName?: string;
      variables?: Record<string, unknown>;
    };
    const query = payload.query ?? '';

    if (query.includes('query Executions')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          data: {
            executions: {
              items: executions,
              pageInfo: {
                page: 0,
                size: 25,
                total: executions.length,
              },
            },
          },
        }),
      });
      return;
    }

    if (query.includes('mutation SubmitExecution')) {
      const created = {
        id: 'exec-1',
        orgId: 'org-operator',
        projectId: 'project-local',
        state: 'QUEUED',
        attemptFence: 1,
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
      };
      executions.push({ id: created.id, projectId: created.projectId, state: created.state, updatedAt: created.updatedAt });
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({ data: { submitExecution: created } }),
      });
      return;
    }

    if (query.includes('mutation CancelExecution')) {
      executions.splice(0, executions.length, ...executions.map((item) => ({ ...item, state: 'CANCELED' })));
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          data: {
            cancelExecution: {
              id: payload.variables?.executionId ?? 'exec-1',
              state: 'CANCELED',
              updatedAt: new Date().toISOString(),
            },
          },
        }),
      });
      return;
    }

    await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ data: {} }) });
  });

  await page.goto('/executions');
  await expect(page.getByRole('heading', { level: 2 })).toContainText('Executions');

  await page.getByRole('button', { name: 'Submit' }).click();
  await expect(page.getByText('Created: exec-1')).toBeVisible();
  await expect(page.getByRole('cell', { name: 'QUEUED' })).toBeVisible();

  await page.getByRole('button', { name: 'Cancel' }).first().click();
  await expect(page.getByRole('cell', { name: 'CANCELED' })).toBeVisible();
});
