<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('dashboard.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('dashboard.subtitle') }}</p>
    </div>

    <div class="grid gap-4 lg:grid-cols-2">
      <Card>
        <CardHeader>
          <CardTitle>{{ t('dashboard.viewerContext') }}</CardTitle>
          <CardDescription>{{ t('dashboard.viewerContextDesc') }}</CardDescription>
        </CardHeader>
        <CardContent>
          <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(viewerContext, null, 2) }}</pre>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{{ t('dashboard.kpiTitle') }}</CardTitle>
        </CardHeader>
        <CardContent class="grid gap-3 sm:grid-cols-2">
          <div class="rounded-lg border border-border/70 bg-background/70 p-3">
            <p class="text-xs text-muted-foreground">{{ t('dashboard.activeSet') }}</p>
            <p class="font-mono text-sm font-semibold">{{ String(data?.pqRegistryStatus?.activeSetId ?? '-') }}</p>
          </div>
          <div class="rounded-lg border border-border/70 bg-background/70 p-3">
            <p class="text-xs text-muted-foreground">{{ t('dashboard.activeBuild') }}</p>
            <p class="font-mono text-sm font-semibold">{{ String(data?.pqRegistryStatus?.activeBuildId ?? '-') }}</p>
          </div>
          <div class="rounded-lg border border-border/70 bg-background/70 p-3">
            <p class="text-xs text-muted-foreground">{{ t('dashboard.budgetMode') }}</p>
            <Badge variant="secondary">{{ String(data?.budgetStatus?.mode ?? '-') }}</Badge>
          </div>
          <div class="rounded-lg border border-border/70 bg-background/70 p-3">
            <p class="text-xs text-muted-foreground">{{ t('dashboard.providerCount') }}</p>
            <p class="font-mono text-sm font-semibold">{{ (data?.providerHealth ?? []).length }}</p>
          </div>
        </CardContent>
      </Card>

      <Card class=" lg:col-span-2">
        <CardHeader>
          <CardTitle>{{ t('dashboard.rawPayloads') }}</CardTitle>
        </CardHeader>
        <CardContent>
          <Tabs default-value="pq" class="w-full">
            <TabsList>
              <TabsTrigger value="pq">PQ</TabsTrigger>
              <TabsTrigger value="budget">Budget</TabsTrigger>
              <TabsTrigger value="providers">Providers</TabsTrigger>
            </TabsList>
            <TabsContent value="pq">
              <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(data?.pqRegistryStatus, null, 2) }}</pre>
            </TabsContent>
            <TabsContent value="budget">
              <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(data?.budgetStatus, null, 2) }}</pre>
            </TabsContent>
            <TabsContent value="providers">
              <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(data?.providerHealth ?? [], null, 2) }}</pre>
            </TabsContent>
          </Tabs>
        </CardContent>
      </Card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useAuthStore } from '@/lib/auth/authStore';
import { fetchDashboard, fetchViewerContext } from '@/lib/graphql/api';

interface DashboardData {
  pqRegistryStatus?: {
    activeSetId?: string;
    activeBuildId?: number;
    graceEnabled?: boolean;
    graceUntil?: string;
  };
  budgetStatus?: {
    mode?: string;
  };
  providerHealth?: Array<Record<string, unknown>>;
}

const { t } = useI18n();
const auth = useAuthStore();
const viewerContext = ref<Record<string, unknown> | null>(null);
const data = ref<DashboardData | null>(null);

onMounted(async () => {
  const orgId = auth.session?.orgId ?? '';
  viewerContext.value = await fetchViewerContext();
  if (orgId) {
    data.value = await fetchDashboard(orgId);
  }
});
</script>
