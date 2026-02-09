<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('approvals.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('approvals.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('approvals.waitingList') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>ID</TableHead>
              <TableHead>{{ t('approvals.titleColumn') }}</TableHead>
              <TableHead>{{ t('approvals.risk') }}</TableHead>
              <TableHead>{{ t('approvals.action') }}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="task in waitingTasks" :key="task.id">
              <TableCell class="font-mono text-xs">{{ task.id }}</TableCell>
              <TableCell>{{ task.title }}</TableCell>
              <TableCell><Badge variant="outline">{{ task.riskLevel }}</Badge></TableCell>
              <TableCell>
                <div class="flex gap-2">
                  <Button size="sm" @click="decide(task.id, true)">{{ t('approvals.approve') }}</Button>
                  <Button size="sm" variant="destructive" @click="decide(task.id, false)">{{ t('approvals.reject') }}</Button>
                </div>
              </TableCell>
            </TableRow>
            <TableRow v-if="waitingTasks.length === 0">
              <TableCell colspan="4" class="text-center text-muted-foreground">{{ t('approvals.empty') }}</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useAuthStore } from '@/lib/auth/authStore';
import { approveTask, fetchTasks } from '@/lib/graphql/api';

interface TaskItem {
  id: string;
  title: string;
  riskLevel: string;
}

const { t } = useI18n();
const auth = useAuthStore();
const waitingTasks = ref<TaskItem[]>([]);

async function load(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }

  waitingTasks.value = await fetchTasks({
    orgId: auth.session.orgId,
    statuses: ['WAITING_APPROVAL'],
  });
}

async function decide(taskId: string, approved: boolean): Promise<void> {
  try {
    await approveTask({
      taskId,
      approved,
      reason: approved ? 'approved-by-operator' : 'rejected-by-operator',
    });
    toast.success(approved ? t('approvals.approveSuccess') : t('approvals.rejectSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
