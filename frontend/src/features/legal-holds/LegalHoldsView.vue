<template>
  <div class="space-y-4 ">
    <div>
      <h2 class="text-2xl font-semibold tracking-tight">{{ t('legalHolds.title') }}</h2>
      <p class="text-sm text-muted-foreground">{{ t('legalHolds.subtitle') }}</p>
    </div>

    <Card class=" max-w-2xl">
      <CardHeader>
        <CardTitle>{{ t('legalHolds.actionTitle') }}</CardTitle>
      </CardHeader>
      <CardContent class="grid gap-4">
        <div class="grid gap-2">
          <Label for="executionId">{{ t('legalHolds.executionId') }}</Label>
          <Input id="executionId" v-model="executionId" class="font-mono" />
        </div>
        <div class="grid gap-2">
          <Label for="reason">{{ t('legalHolds.reason') }}</Label>
          <Textarea id="reason" v-model="reason" rows="3" />
        </div>
        <div class="flex flex-wrap gap-2">
          <Button @click="apply">{{ t('legalHolds.apply') }}</Button>
          <Button variant="secondary" @click="release">{{ t('legalHolds.release') }}</Button>
        </div>
        <Badge v-if="message" variant="outline" class="font-mono w-fit">{{ message }}</Badge>
      </CardContent>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { applyLegalHold, releaseLegalHold } from '@/lib/graphql/api';

const { t } = useI18n();
const executionId = ref('');
const reason = ref('forensics hold');
const message = ref('');

async function apply(): Promise<void> {
  try {
    const data = await applyLegalHold(executionId.value, reason.value);
    message.value = `Applied: ${data?.state ?? '-'}`;
    toast.success(t('legalHolds.applySuccess'));
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}

async function release(): Promise<void> {
  try {
    const data = await releaseLegalHold(executionId.value);
    message.value = `Released: ${data?.state ?? '-'}`;
    toast.success(t('legalHolds.releaseSuccess'));
  } catch (error) {
    toast.error(error instanceof Error ? error.message : t('errors.unknown'));
  }
}
</script>
