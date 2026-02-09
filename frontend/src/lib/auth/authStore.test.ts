import { beforeEach, describe, expect, it } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { useAuthStore } from '@/lib/auth/authStore';

describe('authStore', () => {
  beforeEach(() => {
    localStorage.clear();
    setActivePinia(createPinia());
  });

  it('persists and restores session', () => {
    const store = useAuthStore();
    store.setSession({
      token: 'jwt-token-value',
      userId: 'user-1',
      orgId: 'org-1',
      roles: ['ADMIN'],
      locale: 'tr',
      provider: 'dev-jwt',
    });

    expect(store.isAuthenticated).toBe(true);
    expect(JSON.parse(localStorage.getItem('agentic-session') ?? '{}').orgId).toBe('org-1');

    setActivePinia(createPinia());
    const reloaded = useAuthStore();
    expect(reloaded.session?.userId).toBe('user-1');
    expect(reloaded.activeProvider).toBe('dev-jwt');
  });

  it('clears session on logout state', () => {
    const store = useAuthStore();
    store.setSession({
      token: 'jwt-token-value',
      userId: 'user-1',
      orgId: 'org-1',
      roles: ['ADMIN'],
      locale: 'tr',
      provider: 'dev-jwt',
    });

    store.setSession(null);

    expect(store.isAuthenticated).toBe(false);
    expect(localStorage.getItem('agentic-session')).toBeNull();
  });
});
