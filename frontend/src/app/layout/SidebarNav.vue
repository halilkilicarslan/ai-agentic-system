<template>
  <Sidebar collapsible="icon" variant="inset">
    <SidebarHeader>
      <SidebarMenu>
        <SidebarMenuItem>
          <SidebarMenuButton size="lg" as-child>
            <RouterLink to="/dashboard">
              <div class="flex aspect-square size-8 items-center justify-center rounded-lg bg-sidebar-primary text-sidebar-primary-foreground">
                <Bot class="size-4" />
              </div>
              <div class="grid flex-1 text-left text-sm leading-tight">
                <span class="truncate font-semibold">{{ t('app.title') }}</span>
                <span class="truncate text-xs">{{ t('app.subtitle') }}</span>
              </div>
            </RouterLink>
          </SidebarMenuButton>
        </SidebarMenuItem>
      </SidebarMenu>
    </SidebarHeader>

    <SidebarContent>
      <SidebarGroup>
        <SidebarGroupLabel>Navigation</SidebarGroupLabel>
        <SidebarGroupContent>
          <SidebarMenu>
            <SidebarMenuItem v-for="item in visibleItems" :key="item.to">
              <SidebarMenuButton as-child :is-active="isRouteActive(item.to)" :tooltip="t(item.label)">
                <RouterLink :to="item.to">
                  <component :is="item.icon" />
                  <span>{{ t(item.label) }}</span>
                </RouterLink>
              </SidebarMenuButton>
            </SidebarMenuItem>
          </SidebarMenu>
        </SidebarGroupContent>
      </SidebarGroup>
    </SidebarContent>

    <SidebarFooter>
      <SidebarMenu>
        <SidebarMenuItem>
          <SidebarMenuButton>
            <ShieldCheck />
            <span>RBAC + Audit</span>
          </SidebarMenuButton>
        </SidebarMenuItem>
      </SidebarMenu>
    </SidebarFooter>

    <SidebarRail />
  </Sidebar>
</template>

<script setup lang="ts">
import type { Component } from 'vue';
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';
import {
  Bot,
  CheckSquare,
  ClipboardList,
  FolderKanban,
  Hand,
  ReceiptText,
  ServerCog,
  ShieldCheck,
  ShieldEllipsis,
  Users,
} from 'lucide-vue-next';
import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarGroup,
  SidebarGroupContent,
  SidebarGroupLabel,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
  SidebarRail,
} from '@/components/ui/sidebar';
import { useAuthStore } from '@/lib/auth/authStore';
import { isAllowedForAny } from '@/lib/rbac/rbac';

const { t } = useI18n();
const auth = useAuthStore();
const route = useRoute();

const items: Array<{ to: string; label: string; roles: string[]; icon: Component }> = [
  { to: '/dashboard', label: 'nav.projects', roles: ['VIEWER', 'OPERATOR', 'ADMIN'], icon: FolderKanban },
  { to: '/teams', label: 'nav.teams', roles: ['ADMIN'], icon: Users },
  { to: '/agents', label: 'nav.agents', roles: ['ADMIN'], icon: Bot },
  { to: '/tasks', label: 'nav.tasks', roles: ['VIEWER', 'OPERATOR', 'ADMIN'], icon: ClipboardList },
  { to: '/approvals', label: 'nav.approvals', roles: ['OPERATOR', 'ADMIN'], icon: Hand },
  { to: '/executions', label: 'nav.executions', roles: ['VIEWER', 'OPERATOR', 'ADMIN'], icon: CheckSquare },
  { to: '/providers', label: 'nav.policies', roles: ['VIEWER', 'OPERATOR', 'ADMIN'], icon: ServerCog },
  { to: '/legal-holds', label: 'nav.evidence', roles: ['OPERATOR', 'ADMIN'], icon: ShieldEllipsis },
  { to: '/pq-registry', label: 'nav.pq', roles: ['ADMIN'], icon: ReceiptText },
  { to: '/budget', label: 'nav.budgets', roles: ['VIEWER', 'OPERATOR', 'ADMIN'], icon: ReceiptText },
];

const visibleItems = computed(() =>
  items.filter((item) => isAllowedForAny(auth.session?.roles ?? [], item.roles)),
);

function isRouteActive(path: string): boolean {
  return route.path === path || route.path.startsWith(`${path}/`);
}
</script>
