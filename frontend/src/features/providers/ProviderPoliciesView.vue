<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('providers.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('providers.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('providers.currentPolicies') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>{{ t('providers.provider') }}</TableHead>
              <TableHead>{{ t('providers.allowed') }}</TableHead>
              <TableHead>{{ t('providers.status') }}</TableHead>
              <TableHead>{{ t('providers.updated') }}</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow v-for="item in policies" :key="item.provider">
              <TableCell>{{ item.provider }}</TableCell>
              <TableCell><Badge :variant="item.allowed ? 'secondary' : 'destructive'">{{ String(item.allowed) }}</Badge></TableCell>
              <TableCell>{{ item.status }}</TableCell>
              <TableCell class="font-mono text-xs">{{ item.updatedAt }}</TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </CardContent>
    </Card>

    <Card v-if="canAdmin" class=" max-w-3xl">
      <CardHeader>
        <CardTitle>{{ t('providers.updatePolicy') }}</CardTitle>
      </CardHeader>
      <CardContent class="grid gap-4">
        <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div class="grid gap-2">
            <Label for="provider">{{ t('providers.provider') }}</Label>
            <Input id="provider" v-model="provider" />
          </div>
          <div class="grid gap-2">
            <Label>{{ t('providers.status') }}</Label>
            <Select v-model="status">
              <SelectTrigger>
                <SelectValue :placeholder="t('providers.status')" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="HEALTHY">HEALTHY</SelectItem>
                <SelectItem value="DEGRADED">DEGRADED</SelectItem>
                <SelectItem value="UNAVAILABLE">UNAVAILABLE</SelectItem>
              </SelectContent>
            </Select>
          </div>
        </div>
        <label class="inline-flex items-center gap-2 text-sm font-medium">
          <Checkbox :model-value="allowed" @update:model-value="(checked) => (allowed = Boolean(checked))" />
          {{ t('providers.allowed') }}
        </label>
        <div>
          <Button @click="save">{{ t('providers.save') }}</Button>
        </div>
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
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { useAuthStore } from '@/lib/auth/authStore';
import { fetchProviderPolicies, setProviderPolicy } from '@/lib/graphql/api';
import { isAllowedForAny } from '@/lib/rbac/rbac';

interface ProviderPolicy {
  provider: string;
  allowed: boolean;
  status: 'HEALTHY' | 'DEGRADED' | 'UNAVAILABLE';
  updatedAt: string;
}

const { t } = useI18n();
const auth = useAuthStore();
const canAdmin = computed(() => isAllowedForAny(auth.session?.roles ?? [], ['ADMIN']));

const policies = ref<ProviderPolicy[]>([]);
const provider = ref('');
const status = ref<'HEALTHY' | 'DEGRADED' | 'UNAVAILABLE'>('HEALTHY');
const allowed = ref(true);

async function load(): Promise<void> {
  policies.value = await fetchProviderPolicies();
}

async function save(): Promise<void> {
  try {
    await setProviderPolicy({ provider: provider.value, status: status.value, allowed: allowed.value });
    toast.success(t('providers.saveSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
