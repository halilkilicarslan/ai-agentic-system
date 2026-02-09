<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('pq.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('pq.subtitle') }}</p>
    </div>

    <Card>
      <CardHeader class="flex flex-row items-center justify-between">
        <CardTitle>{{ t('pq.statusTitle') }}</CardTitle>
        <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
      </CardHeader>
      <CardContent>
        <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(status, null, 2) }}</pre>
      </CardContent>
    </Card>

    <div class="grid gap-4 xl:grid-cols-2">
      <Card>
        <CardHeader>
          <CardTitle>{{ t('pq.publishTitle') }}</CardTitle>
          <CardDescription>{{ t('pq.publishDesc') }}</CardDescription>
        </CardHeader>
        <CardContent class="grid gap-4">
          <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
            <div class="grid gap-2">
              <Label>{{ t('pq.buildId') }}</Label>
              <Input v-model.number="publishBuildId" type="number" />
            </div>
            <div class="grid gap-2">
              <Label>{{ t('pq.schemaVersion') }}</Label>
              <Input v-model="schemaVersion" />
            </div>
          </div>
          <div class="grid gap-2">
            <Label>{{ t('pq.signature') }}</Label>
            <Input v-model="signature" />
          </div>
          <div class="grid gap-2">
            <Label>{{ t('pq.kid') }}</Label>
            <Input v-model="kid" />
          </div>
          <div class="grid gap-2">
            <Label>{{ t('pq.queryCount') }}</Label>
            <Badge variant="outline" class="w-fit">{{ manifestQueries.length }}</Badge>
          </div>
          <Button @click="publish">{{ t('pq.publishAction') }}</Button>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{{ t('pq.switchTitle') }}</CardTitle>
          <CardDescription>{{ t('pq.switchDesc') }}</CardDescription>
        </CardHeader>
        <CardContent class="grid gap-4">
          <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
            <div class="grid gap-2">
              <Label>{{ t('pq.activeSetId') }}</Label>
              <Input v-model="activeSetId" />
            </div>
            <div class="grid gap-2">
              <Label>{{ t('pq.candidateBuildId') }}</Label>
              <Input v-model.number="candidateBuildId" type="number" />
            </div>
          </div>
          <label class="inline-flex items-center gap-2 text-sm font-medium">
            <Checkbox
              :model-value="rollbackAuthorized"
              @update:model-value="(checked) => (rollbackAuthorized = Boolean(checked))"
            />
            {{ t('pq.rollbackAuthorized') }}
          </label>
          <Button variant="secondary" @click="switchSet">{{ t('pq.switchAction') }}</Button>
        </CardContent>
      </Card>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('pq.manifestPreview') }}</CardTitle>
      </CardHeader>
      <CardContent>
        <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(localManifest, null, 2) }}</pre>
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
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { fetchPqStatus, publishPqManifest, switchPqActiveSet } from '@/lib/graphql/api';

interface ManifestQuery {
  name: string;
  hash: string;
  operationType: 'query' | 'mutation';
}

interface LocalManifest {
  schema_version: string;
  build_id: number;
  generated_at: string;
  queries: ManifestQuery[];
  signature: string;
  kid: string;
}

const { t } = useI18n();
const status = ref<Record<string, unknown> | null>(null);
const localManifest = ref<LocalManifest | null>(null);
const manifestQueries = ref<ManifestQuery[]>([]);
const publishBuildId = ref(1);
const schemaVersion = ref('1.0.0');
const signature = ref('unsigned-dev');
const kid = ref('dev-kid');
const activeSetId = ref('');
const candidateBuildId = ref(1);
const rollbackAuthorized = ref(false);

async function loadLocalManifest(): Promise<void> {
  try {
    const response = await fetch('/pq-manifest.json', { cache: 'no-store' });
    if (!response.ok) {
      return;
    }
    const manifest = (await response.json()) as LocalManifest;
    localManifest.value = manifest;
    manifestQueries.value = manifest.queries ?? [];
    publishBuildId.value = manifest.build_id;
    schemaVersion.value = manifest.schema_version;
    signature.value = manifest.signature;
    kid.value = manifest.kid;
  } catch {
    // Optional in dev environments.
  }
}

async function load(): Promise<void> {
  status.value = await fetchPqStatus();
  await loadLocalManifest();
}

async function publish(): Promise<void> {
  try {
    await publishPqManifest({
      schemaVersion: schemaVersion.value,
      buildId: publishBuildId.value,
      generatedAt: localManifest.value?.generated_at ?? new Date().toISOString(),
      signature: signature.value,
      kid: kid.value,
      queries: manifestQueries.value,
    });
    toast.success(t('pq.publishSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

async function switchSet(): Promise<void> {
  try {
    await switchPqActiveSet({
      activeSetId: activeSetId.value,
      candidateBuildId: candidateBuildId.value,
      rollbackAuthorized: rollbackAuthorized.value,
      requestedGraceSeconds: 7200,
    });
    toast.success(t('pq.switchSuccess'));
    await load();
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

onMounted(load);
</script>
