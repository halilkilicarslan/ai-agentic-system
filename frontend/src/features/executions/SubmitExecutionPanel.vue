<template>
  <Card class=" border-border/70">
    <CardHeader>
      <CardTitle>{{ t('executions.submitTitle') }}</CardTitle>
      <CardDescription>{{ t('executions.submitDesc') }}</CardDescription>
    </CardHeader>
    <CardContent class="grid gap-4">
      <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
        <div class="grid gap-2">
          <Label for="projectId">{{ t('executions.projectId') }}</Label>
          <Input id="projectId" v-model="projectId" />
        </div>
        <div class="grid gap-2">
          <Label for="taskType">{{ t('executions.taskType') }}</Label>
          <Input id="taskType" v-model="taskType" />
        </div>
      </div>
      <div class="grid gap-2">
        <Label for="payload">{{ t('executions.payload') }}</Label>
        <Textarea id="payload" v-model="payload" rows="4" class="font-mono" />
      </div>
      <div class="flex flex-wrap items-center justify-between gap-2">
        <Button :disabled="busy" @click="submit">{{ t('executions.submitAction') }}</Button>
        <Badge v-if="message" variant="secondary" class="font-mono">{{ message }}</Badge>
      </div>
    </CardContent>
  </Card>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { useAuthStore } from '@/lib/auth/authStore';
import { submitExecution } from '@/lib/graphql/api';

const { t } = useI18n();
const emit = defineEmits<{ created: [] }>();
const auth = useAuthStore();

const projectId = ref('project-local');
const taskType = ref('default');
const payload = ref('{"hello":"world"}');
const busy = ref(false);
const message = ref('');

async function submit(): Promise<void> {
  busy.value = true;
  message.value = '';
  try {
    const execution = await submitExecution({
      orgId: auth.session?.orgId,
      projectId: projectId.value,
      taskType: taskType.value,
      payload: payload.value,
    });
    message.value = `Created: ${execution?.id ?? '-'}`;
    toast.success(t('executions.submitSuccess'));
    emit('created');
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  } finally {
    busy.value = false;
  }
}
</script>
