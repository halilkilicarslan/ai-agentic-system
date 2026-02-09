<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('teams.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('teams.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('teams.createTitle') }}</CardTitle>
      </CardHeader>
      <CardContent class="grid gap-4 md:grid-cols-2 xl:grid-cols-5">
        <div class="grid gap-2">
          <Label>{{ t('teams.name') }}</Label>
          <Input v-model="form.name" />
        </div>
        <div class="grid gap-2">
          <Label>{{ t('teams.projectId') }}</Label>
          <Input v-model="form.projectId" />
        </div>
        <div class="grid gap-2">
          <Label>{{ t('teams.defaultMode') }}</Label>
          <Select v-model="form.defaultMode">
            <SelectTrigger><SelectValue placeholder="mode" /></SelectTrigger>
            <SelectContent>
              <SelectItem value="STATIC">STATIC</SelectItem>
              <SelectItem value="DELEGATED">DELEGATED</SelectItem>
              <SelectItem value="AUTO">AUTO</SelectItem>
            </SelectContent>
          </Select>
        </div>
        <div class="grid gap-2">
          <Label>{{ t('teams.riskLevel') }}</Label>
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
          <Button @click="onCreate">{{ t('teams.create') }}</Button>
        </div>
      </CardContent>
    </Card>

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('teams.listTitle') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>ID</TableHead>
              <TableHead>{{ t('teams.name') }}</TableHead>
              <TableHead>{{ t('teams.projectId') }}</TableHead>
              <TableHead>{{ t('teams.defaultMode') }}</TableHead>
              <TableHead>{{ t('teams.riskLevel') }}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="team in teams" :key="team.id">
              <TableCell class="font-mono text-xs">{{ team.id }}</TableCell>
              <TableCell>{{ team.name }}</TableCell>
              <TableCell class="font-mono text-xs">{{ team.projectId }}</TableCell>
              <TableCell><Badge variant="secondary">{{ team.defaultMode }}</Badge></TableCell>
              <TableCell><Badge variant="outline">{{ team.riskLevel }}</Badge></TableCell>
            </TableRow>
            <TableRow v-if="teams.length === 0">
              <TableCell colspan="5" class="text-center text-muted-foreground">{{ t('teams.empty') }}</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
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
import { createTeam, fetchTeams } from '@/lib/graphql/api';

interface TeamItem {
  id: string;
  projectId: string;
  name: string;
  defaultMode: string;
  riskLevel: string;
}

const { t } = useI18n();
const auth = useAuthStore();
const teams = ref<TeamItem[]>([]);

const form = reactive({
  projectId: '00000000-0000-0000-0000-000000000000',
  name: '',
  defaultMode: 'AUTO',
  riskLevel: 'MEDIUM',
});

async function load(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }
  teams.value = await fetchTeams(auth.session.orgId);
}

async function onCreate(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }
  if (!form.name.trim()) {
    toast.error(t('errors.validationDefault'));
    return;
  }

  try {
    await createTeam({
      orgId: auth.session.orgId,
      projectId: form.projectId,
      name: form.name,
      defaultMode: form.defaultMode,
      riskLevel: form.riskLevel,
    });
    form.name = '';
    toast.success(t('teams.createSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
