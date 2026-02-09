<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('tasks.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('tasks.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('tasks.createTitle') }}</CardTitle>
      </CardHeader>
      <CardContent class="grid gap-4 md:grid-cols-2 xl:grid-cols-6">
        <div class="grid gap-2">
          <Label>{{ t('tasks.team') }}</Label>
          <Select v-model="form.teamId">
            <SelectTrigger><SelectValue :placeholder="t('tasks.team')" /></SelectTrigger>
            <SelectContent>
              <SelectItem v-for="team in teams" :key="team.id" :value="team.id">{{ team.name }}</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid gap-2 xl:col-span-2">
          <Label>{{ t('tasks.taskTitle') }}</Label>
          <Input v-model="form.title" />
        </div>
        <div class="grid gap-2">
          <Label>{{ t('tasks.mode') }}</Label>
          <Select v-model="form.mode">
            <SelectTrigger><SelectValue placeholder="mode" /></SelectTrigger>
            <SelectContent>
              <SelectItem value="STATIC">STATIC</SelectItem>
              <SelectItem value="DELEGATED">DELEGATED</SelectItem>
              <SelectItem value="AUTO">AUTO</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid gap-2">
          <Label>{{ t('tasks.risk') }}</Label>
          <Select v-model="form.riskLevel">
            <SelectTrigger><SelectValue placeholder="risk" /></SelectTrigger>
            <SelectContent>
              <SelectItem value="LOW">LOW</SelectItem>
              <SelectItem value="MEDIUM">MEDIUM</SelectItem>
              <SelectItem value="HIGH">HIGH</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid items-end">
          <Button @click="onCreate">{{ t('tasks.create') }}</Button>
        </div>
        <div class="grid gap-2 md:col-span-2 xl:col-span-6">
          <Label>{{ t('tasks.description') }}</Label>
          <Textarea v-model="form.description" rows="2" />
        </div>
      </CardContent>
    </Card>

    <div class="grid gap-4 xl:grid-cols-4">
      <Card v-for="column in columns" :key="column.status">
        <CardHeader class="pb-2">
          <CardTitle class="text-base">{{ column.label }}</CardTitle>
          <CardDescription>{{ tasksByStatus(column.status).length }} {{ t('tasks.items') }}</CardDescription>
        </CardHeader>
        <CardContent class="space-y-3">
          <div
            v-for="task in tasksByStatus(column.status)"
            :key="task.id"
            class="rounded-lg border border-border/70 bg-background/70 p-3"
          >
            <div class="mb-2 flex items-start justify-between gap-2">
              <RouterLink :to="`/tasks/${task.id}`" class="font-semibold hover:underline">{{ task.title }}</RouterLink>
              <Badge variant="outline">{{ task.riskLevel }}</Badge>
            </div>
            <p class="mb-2 line-clamp-2 text-xs text-muted-foreground">{{ task.description || '-' }}</p>
            <div class="grid gap-2">
              <Select v-model="agentSelection[task.id]">
                <SelectTrigger>
                  <SelectValue :placeholder="t('tasks.assignAgent')" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem v-for="agent in agents" :key="agent.id" :value="agent.id">
                    {{ agent.name }}
                  </SelectItem>
                </SelectContent>
              </Select>
              <div class="grid grid-cols-2 gap-2">
                <Button variant="secondary" size="sm" @click="onAssign(task.id)">{{ t('tasks.assign') }}</Button>
                <Button size="sm" @click="onRun(task.id)">{{ t('tasks.run') }}</Button>
              </div>
            </div>
          </div>
          <p v-if="tasksByStatus(column.status).length === 0" class="text-xs text-muted-foreground">{{ t('tasks.emptyColumn') }}</p>
        </CardContent>
      </Card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Textarea } from '@/components/ui/textarea';
import { useAuthStore } from '@/lib/auth/authStore';
import { assignTask, createTask, fetchAgents, fetchTasks, fetchTeams, runTask } from '@/lib/graphql/api';

interface TeamItem {
  id: string;
  name: string;
  projectId: string;
}

interface AgentItem {
  id: string;
  name: string;
}

interface TaskItem {
  id: string;
  title: string;
  description?: string;
  status: string;
  riskLevel: string;
  teamId: string;
  projectId: string;
  requiresApproval: boolean;
}

const { t } = useI18n();
const auth = useAuthStore();
const teams = ref<TeamItem[]>([]);
const agents = ref<AgentItem[]>([]);
const tasks = ref<TaskItem[]>([]);
const agentSelection = reactive<Record<string, string>>({});

const form = reactive({
  teamId: '',
  title: '',
  description: 'backend and frontend delivery',
  mode: 'AUTO',
  riskLevel: 'MEDIUM',
});

const columns = [
  { status: 'NEW', label: 'NEW' },
  { status: 'PLANNING', label: 'PLANNING' },
  { status: 'WAITING_APPROVAL', label: 'WAITING_APPROVAL' },
  { status: 'DONE', label: 'DONE' },
];

function tasksByStatus(status: string): TaskItem[] {
  return tasks.value.filter((task) => task.status === status);
}

async function load(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }

  teams.value = await fetchTeams(auth.session.orgId);
  if (!form.teamId && teams.value.length > 0) {
    form.teamId = teams.value[0].id;
  }
  agents.value = await fetchAgents(auth.session.orgId, undefined);
  tasks.value = await fetchTasks({ orgId: auth.session.orgId }, { page: 0, size: 100 });
}

async function onCreate(): Promise<void> {
  if (!auth.session?.orgId || !form.teamId || !form.title.trim()) {
    toast.error(t('errors.validationDefault'));
    return;
  }

  const selectedTeam = teams.value.find((team) => team.id === form.teamId);
  if (!selectedTeam) {
    toast.error(t('errors.validationDefault'));
    return;
  }

  try {
    await createTask({
      orgId: auth.session.orgId,
      projectId: selectedTeam.projectId,
      teamId: form.teamId,
      title: form.title,
      description: form.description,
      mode: form.mode,
      riskLevel: form.riskLevel,
      requiresApproval: form.riskLevel === 'HIGH',
    });
    form.title = '';
    toast.success(t('tasks.createSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

async function onAssign(taskId: string): Promise<void> {
  const agentId = agentSelection[taskId];
  if (!agentId) {
    toast.error(t('tasks.selectAgentError'));
    return;
  }

  try {
    await assignTask({ taskId, agentId });
    toast.success(t('tasks.assignSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

async function onRun(taskId: string): Promise<void> {
  try {
    await runTask({ taskId });
    toast.success(t('tasks.runSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
