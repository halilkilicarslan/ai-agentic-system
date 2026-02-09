<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('agents.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('agents.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('agents.createTitle') }}</CardTitle>
      </CardHeader>
      <CardContent class="grid gap-4 md:grid-cols-2 xl:grid-cols-6">
        <div class="grid gap-2">
          <Label>{{ t('agents.team') }}</Label>
          <Select v-model="form.teamId">
            <SelectTrigger><SelectValue :placeholder="t('agents.teamPlaceholder')" /></SelectTrigger>
            <SelectContent>
              <SelectItem v-for="team in teams" :key="team.id" :value="team.id">{{ team.name }}</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid gap-2">
          <Label>{{ t('agents.name') }}</Label>
          <Input v-model="form.name" />
        </div>
        <div class="grid gap-2">
          <Label>{{ t('agents.type') }}</Label>
          <Select v-model="form.agentType">
            <SelectTrigger><SelectValue placeholder="type" /></SelectTrigger>
            <SelectContent>
              <SelectItem value="TEAM_LEAD">TEAM_LEAD</SelectItem>
              <SelectItem value="BACKEND_DEV">BACKEND_DEV</SelectItem>
              <SelectItem value="FRONTEND_DEV">FRONTEND_DEV</SelectItem>
              <SelectItem value="QA">QA</SelectItem>
              <SelectItem value="SECURITY">SECURITY</SelectItem>
              <SelectItem value="RELEASE_MANAGER">RELEASE_MANAGER</SelectItem>
              <SelectItem value="DOCS">DOCS</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid gap-2">
          <Label>{{ t('agents.modelProfile') }}</Label>
          <Input v-model="form.modelProfile" />
        </div>
        <div class="grid gap-2">
          <Label>{{ t('agents.tools') }}</Label>
          <Input v-model="form.tools" :placeholder="t('agents.toolsHint')" />
        </div>
        <div class="grid items-end">
          <Button @click="onCreate">{{ t('agents.create') }}</Button>
        </div>
      </CardContent>
    </Card>

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('agents.listTitle') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{{ t('agents.name') }}</TableHead>
              <TableHead>{{ t('agents.team') }}</TableHead>
              <TableHead>{{ t('agents.type') }}</TableHead>
              <TableHead>{{ t('agents.modelProfile') }}</TableHead>
              <TableHead>{{ t('agents.tools') }}</TableHead>
              <TableHead>{{ t('agents.active') }}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="agent in agents" :key="agent.id">
              <TableCell>{{ agent.name }}</TableCell>
              <TableCell class="font-mono text-xs">{{ teamName(agent.teamId) }}</TableCell>
              <TableCell><Badge variant="secondary">{{ agent.agentType }}</Badge></TableCell>
              <TableCell class="font-mono text-xs">{{ agent.modelProfile }}</TableCell>
              <TableCell class="font-mono text-xs">{{ (agent.toolAllowlist ?? []).join(', ') }}</TableCell>
              <TableCell>
                <Badge :variant="agent.active ? 'outline' : 'destructive'">{{ agent.active ? 'active' : 'inactive' }}</Badge>
              </TableCell>
            </TableRow>
            <TableRow v-if="agents.length === 0">
              <TableCell colspan="6" class="text-center text-muted-foreground">{{ t('agents.empty') }}</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useAuthStore } from '@/lib/auth/authStore';
import { createAgent, fetchAgents, fetchTeams } from '@/lib/graphql/api';

interface TeamItem {
  id: string;
  name: string;
}

interface AgentItem {
  id: string;
  teamId: string;
  name: string;
  agentType: string;
  modelProfile: string;
  toolAllowlist: string[];
  active: boolean;
}

const { t } = useI18n();
const auth = useAuthStore();
const teams = ref<TeamItem[]>([]);
const agents = ref<AgentItem[]>([]);

const form = reactive({
  teamId: '',
  name: '',
  agentType: 'BACKEND_DEV',
  modelProfile: 'gpt-5',
  tools: 'read.fs,search.code,test.run',
});

const teamMap = computed(() => new Map(teams.value.map((team) => [team.id, team.name])));

function teamName(teamId: string): string {
  return teamMap.value.get(teamId) ?? teamId;
}

async function load(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }

  teams.value = await fetchTeams(auth.session.orgId);
  if (!form.teamId && teams.value.length > 0) {
    form.teamId = teams.value[0].id;
  }
  agents.value = await fetchAgents(auth.session.orgId, form.teamId || undefined);
}

async function onCreate(): Promise<void> {
  if (!auth.session?.orgId || !form.teamId || !form.name.trim()) {
    toast.error(t('errors.validationDefault'));
    return;
  }

  try {
    await createAgent({
      orgId: auth.session.orgId,
      teamId: form.teamId,
      name: form.name,
      agentType: form.agentType,
      modelProfile: form.modelProfile,
      toolAllowlist: form.tools
        .split(',')
        .map((item) => item.trim())
        .filter(Boolean),
      active: true,
    });
    form.name = '';
    toast.success(t('agents.createSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
