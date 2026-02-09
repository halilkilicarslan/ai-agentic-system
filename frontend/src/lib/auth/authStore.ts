import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import type { AuthSession } from './types';

const STORAGE_KEY = 'agentic-session';

function loadSession(): AuthSession | null {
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

export const useAuthStore = defineStore('auth', () => {
  const session = ref<AuthSession | null>(loadSession());

  function setSession(next: AuthSession | null): void {
    session.value = next;
    if (next) {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
      return;
    }
    localStorage.removeItem(STORAGE_KEY);
  }

  const isAuthenticated = computed(() => Boolean(session.value?.token));
  const activeProvider = computed(() => session.value?.provider ?? 'dev-jwt');

  return {
    session,
    isAuthenticated,
    activeProvider,
    setSession,
  };
});
