<template>
  <div class="space-y-4 ">
    <div class="flex items-center justify-between">
      <div>
        <h2 class="text-2xl font-semibold tracking-tight">{{ t('executionDetail.title') }}</h2>
        <p class="text-sm text-muted-foreground font-mono">{{ String(route.params.id) }}</p>
      </div>
      <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('executionDetail.execution') }}</CardTitle>
      </CardHeader>
      <CardContent>
        <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(execution, null, 2) }}</pre>
      </CardContent>
    </Card>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('executionDetail.attempts') }}</CardTitle>
      </CardHeader>
      <CardContent>
        <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(attempts, null, 2) }}</pre>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { fetchAttempts, fetchExecution } from '@/lib/graphql/api';

const { t } = useI18n();
const route = useRoute();
const execution = ref<Record<string, unknown> | null>(null);
const attempts = ref<Record<string, unknown>[]>([]);

async function load(): Promise<void> {
  const id = String(route.params.id);
  execution.value = await fetchExecution(id);
  attempts.value = await fetchAttempts(id);
}

onMounted(load);
</script>
