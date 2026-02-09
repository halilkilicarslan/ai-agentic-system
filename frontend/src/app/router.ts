import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '@/lib/auth/authStore';
import AppLayout from '@/app/layout/AppLayout.vue';
import LoginView from '@/features/auth/LoginView.vue';
import DashboardView from '@/features/dashboard/DashboardView.vue';
import ExecutionsListView from '@/features/executions/ExecutionsListView.vue';
import ExecutionDetailView from '@/features/executions/ExecutionDetailView.vue';
import LegalHoldsView from '@/features/legal-holds/LegalHoldsView.vue';
import ProviderPoliciesView from '@/features/providers/ProviderPoliciesView.vue';
import PqRegistryView from '@/features/pq-registry/PqRegistryView.vue';
import BudgetView from '@/features/budget/BudgetView.vue';
import TeamsView from '@/features/teams/TeamsView.vue';
import AgentsView from '@/features/agents/AgentsView.vue';
import TasksBoardView from '@/features/tasks/TasksBoardView.vue';
import TaskDetailView from '@/features/tasks/TaskDetailView.vue';
import ApprovalsView from '@/features/approvals/ApprovalsView.vue';
import { isAllowedForAny } from '@/lib/rbac/rbac';

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { public: true },
    },
    {
      path: '/',
      component: AppLayout,
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', component: DashboardView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'executions', component: ExecutionsListView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'executions/:id', component: ExecutionDetailView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'legal-holds', component: LegalHoldsView, meta: { roles: ['OPERATOR', 'ADMIN'] } },
        { path: 'providers', component: ProviderPoliciesView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'pq-registry', component: PqRegistryView, meta: { roles: ['ADMIN'] } },
        { path: 'budget', component: BudgetView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'teams', component: TeamsView, meta: { roles: ['ADMIN'] } },
        { path: 'agents', component: AgentsView, meta: { roles: ['ADMIN'] } },
        { path: 'tasks', component: TasksBoardView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'tasks/:id', component: TaskDetailView, meta: { roles: ['VIEWER', 'OPERATOR', 'ADMIN'] } },
        { path: 'approvals', component: ApprovalsView, meta: { roles: ['OPERATOR', 'ADMIN'] } },
      ],
    },
  ],
});

router.beforeEach((to) => {
  const auth = useAuthStore();
  if (to.meta.public) {
    return true;
  }
  if (!auth.isAuthenticated) {
    return '/login';
  }
  const requiredRoles = (to.meta.roles as string[] | undefined) ?? [];
  if (!isAllowedForAny(auth.session?.roles ?? [], requiredRoles)) {
    return '/dashboard';
  }
  return true;
});

export default router;
