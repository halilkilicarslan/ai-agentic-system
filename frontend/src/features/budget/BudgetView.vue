<template>
  <div class="space-y-4 ">
    <div class="flex items-center justify-between">
      <div>
        <h2 class="text-2xl font-semibold tracking-tight">{{ t('budget.title') }}</h2>
        <p class="text-sm text-muted-foreground">{{ t('budget.subtitle') }}</p>
      </div>
      <Button variant="secondary" @click="load">{{ t('common.refresh') }}</Button>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('budget.current') }}</CardTitle>
      </CardHeader>
      <CardContent>
        <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(status, null, 2) }}</pre>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { useAuthStore } from '@/lib/auth/authStore';
import { fetchBudget } from '@/lib/graphql/api';

const { t } = useI18n();
const auth = useAuthStore();
const status = ref<Record<string, unknown> | null>(null);

async function load(): Promise<void> {
  if (!auth.session?.orgId) {
    return;
  }
  status.value = await fetchBudget(auth.session.orgId);
}

onMounted(load);
</script>
