<template>
  <div class="space-y-4 ">
    <div class="flex items-center justify-between">
      <div>
        <h2 class="text-2xl font-semibold tracking-tight">{{ t('taskDetail.title') }}</h2>
        <p class="text-sm text-muted-foreground font-mono text-xs">{{ route.params.id }}</p>
      </div>
      <Button variant="secondary" size="sm" @click="load">{{ t('common.refresh') }}</Button>
    </div>

    <div class="grid gap-4 xl:grid-cols-[1.2fr_1fr]">
      <Card>
        <CardHeader>
          <CardTitle>{{ t('taskDetail.summary') }}</CardTitle>
        </CardHeader>
        <CardContent>
          <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(task, null, 2) }}</pre>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{{ t('taskDetail.executionPlan') }}</CardTitle>
        </CardHeader>
        <CardContent>
          <pre class="font-mono overflow-auto rounded-md bg-muted/60 p-3 text-xs">{{ JSON.stringify(plan, null, 2) }}</pre>
        </CardContent>
      </Card>
    </div>

    <Card>
      <CardHeader>
        <CardTitle>{{ t('taskDetail.timeline') }}</CardTitle>
      </CardHeader>
      <CardContent>
        <ScrollArea class="h-[320px] pr-3">
          <div class="space-y-2">
            <div
              v-for="event in events"
              :key="event.id"
              class="rounded-lg border border-border/60 bg-background/70 p-3"
            >
              <div class="mb-1 flex items-center justify-between gap-2">
                <Badge variant="secondary">{{ event.eventType }}</Badge>
                <span class="font-mono text-[11px] text-muted-foreground">{{ event.createdAt }}</span>
              </div>
              <p class="font-mono text-xs">status: {{ event.status || '-' }}</p>
              <pre class="font-mono mt-2 overflow-auto rounded bg-muted/50 p-2 text-[11px]">{{ JSON.stringify(event.payload, null, 2) }}</pre>
            </div>
            <p v-if="events.length === 0" class="text-sm text-muted-foreground">{{ t('taskDetail.emptyEvents') }}</p>
          </div>
        </ScrollArea>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { ScrollArea } from '@/components/ui/scroll-area';
import { fetchExecutionPlan, fetchTask, subscribeTaskEvents } from '@/lib/graphql/api';

interface TaskEvent {
  id: string;
  eventType: string;
  status?: string;
  payload?: Record<string, unknown>;
  createdAt: string;
}

const { t } = useI18n();
const route = useRoute();
const task = ref<Record<string, unknown> | null>(null);
const plan = ref<Record<string, unknown> | null>(null);
const events = ref<TaskEvent[]>([]);
let unsubscribe: (() => void) | null = null;

async function load(): Promise<void> {
  const taskId = String(route.params.id ?? '');
  if (!taskId) {
    return;
  }

  task.value = await fetchTask(taskId);
  plan.value = await fetchExecutionPlan(taskId);
}

onMounted(async () => {
  await load();

  const taskId = String(route.params.id ?? '');
  if (!taskId) {
    return;
  }

  unsubscribe = subscribeTaskEvents(
    taskId,
    (event) => {
      events.value = [event as unknown as TaskEvent, ...events.value].slice(0, 200);
    },
    (error) => {
      toast.error(error instanceof Error ? error.message : t('errors.unknown'));
    },
  );
});

onUnmounted(() => {
  unsubscribe?.();
});
</script>
