<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('executions.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('executions.subtitle') }}</p>
    </div>

    <SubmitExecutionPanel v-if="canMutate" @created="load" />

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('executions.tableTitle') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>ID</TableHead>
              <TableHead>{{ t('executions.projectId') }}</TableHead>
              <TableHead>{{ t('executions.state') }}</TableHead>
              <TableHead>{{ t('executions.updatedAt') }}</TableHead>
              <TableHead v-if="canMutate">{{ t('executions.action') }}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="item in items" :key="item.id">
              <TableCell class="font-mono text-xs"><RouterLink :to="`/executions/${item.id}`">{{ item.id }}</RouterLink></TableCell>
              <TableCell>{{ item.projectId }}</TableCell>
              <TableCell><Badge variant="outline">{{ item.state }}</Badge></TableCell>
              <TableCell class="font-mono text-xs">{{ item.updatedAt }}</TableCell>
              <TableCell v-if="canMutate">
                <Button variant="destructive" size="sm" @click="cancel(item.id)">{{ t('executions.cancel') }}</Button>
              </TableCell>
            </TableRow>
            <TableRow v-if="items.length === 0">
              <TableCell :colspan="canMutate ? 5 : 4" class="text-center text-muted-foreground">
                {{ t('executions.empty') }}
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import SubmitExecutionPanel from '@/features/executions/SubmitExecutionPanel.vue';
import { useAuthStore } from '@/lib/auth/authStore';
import { cancelExecution, fetchExecutions } from '@/lib/graphql/api';
import { isAllowedForAny } from '@/lib/rbac/rbac';

interface ExecutionItem {
  id: string;
  projectId: string;
  state: string;
  updatedAt: string;
}

const { t } = useI18n();
const auth = useAuthStore();
const items = ref<ExecutionItem[]>([]);
const canMutate = computed(() => isAllowedForAny(auth.session?.roles ?? [], ['OPERATOR', 'ADMIN']));

async function load(): Promise<void> {
  const data = await fetchExecutions({ orgId: auth.session?.orgId }, 0, 25);
  items.value = data?.items ?? [];
}

async function cancel(id: string): Promise<void> {
  try {
    await cancelExecution(id);
    toast.success(t('executions.cancelSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
