<template>
  <div class="grid min-h-[80vh] place-items-center px-2 py-8">
    <Card class=" w-full max-w-3xl border-border/70">
      <CardHeader class="space-y-2">
        <CardTitle class="text-2xl">{{ t('auth.login') }}</CardTitle>
        <CardDescription>{{ t('auth.loginDescription') }}</CardDescription>
        <Badge variant="outline" class="w-fit">mode: {{ authMode }}</Badge>
      </CardHeader>
      <CardContent class="space-y-5">
        <div class="grid gap-2">
          <Label for="token">{{ t('auth.token') }}</Label>
          <Textarea
            id="token"
            v-model="form.token"
            rows="4"
            :placeholder="t('auth.tokenPlaceholder')"
            :disabled="authMode === 'oidc'"
          />
        </div>

        <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div class="grid gap-2">
            <Label for="orgId">{{ t('auth.orgId') }}</Label>
            <Input id="orgId" v-model="form.orgId" />
          </div>
          <div class="grid gap-2">
            <Label for="userId">{{ t('auth.userId') }}</Label>
            <Input id="userId" v-model="form.userId" />
          </div>
        </div>

        <div class="grid gap-2">
          <Label>{{ t('auth.roles') }}</Label>
          <div class="flex flex-wrap gap-4 rounded-lg border border-border/70 bg-background/70 p-3">
            <label v-for="role in roleOptions" :key="role" class="inline-flex items-center gap-2">
              <Checkbox :model-value="form.roles.includes(role)" @update:model-value="(checked) => onRoleToggle(role, Boolean(checked))" />
              <span class="text-sm font-medium">{{ role }}</span>
            </label>
          </div>
        </div>

        <div class="grid gap-2 md:w-52">
          <Label>{{ t('auth.locale') }}</Label>
          <Select v-model="form.locale">
            <SelectTrigger>
              <SelectValue :placeholder="t('auth.locale')" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="tr">TR</SelectItem>
              <SelectItem value="en">EN</SelectItem>
            </SelectContent>
          </Select>
        </div>

        <Alert v-if="error" variant="destructive">
          <AlertTitle>{{ t('errors.validationTitle') }}</AlertTitle>
          <AlertDescription>{{ error }}</AlertDescription>
        </Alert>
      </CardContent>
      <CardFooter class="justify-between">
        <p class="text-xs text-muted-foreground">{{ t('auth.modeHint') }}</p>
        <Button @click="onSubmit">{{ t('auth.login') }}</Button>
      </CardFooter>
    </Card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { toast } from 'vue-sonner';
import { z } from 'zod';
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from '@/components/ui/card';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Textarea } from '@/components/ui/textarea';
import { useAuthStore } from '@/lib/auth/authStore';
import { devJwtProvider } from '@/lib/auth/providers/devJwtProvider';
import { oidcProvider } from '@/lib/auth/providers/oidcProvider';
import type { Role } from '@/lib/auth/types';

const { t, locale } = useI18n();
const router = useRouter();
const auth = useAuthStore();
const error = ref('');
const roleOptions: Role[] = ['VIEWER', 'OPERATOR', 'ADMIN'];
const authMode = (import.meta.env.VITE_AUTH_MODE ?? 'dev-jwt') as 'dev-jwt' | 'oidc';

const baseSchema = z.object({
  orgId: z.string().min(2),
  userId: z.string().min(2),
  roles: z.array(z.enum(['VIEWER', 'OPERATOR', 'ADMIN'])).min(1),
  locale: z.enum(['tr', 'en']),
});

const form = reactive<{
  token: string;
  orgId: string;
  userId: string;
  roles: Role[];
  locale: 'tr' | 'en';
}>({
  token: '',
  orgId: '11111111-1111-1111-1111-111111111111',
  userId: 'user-local',
  roles: ['ADMIN'],
  locale: 'tr',
});

function onRoleToggle(role: Role, checked: boolean): void {
  if (checked && !form.roles.includes(role)) {
    form.roles.push(role);
    return;
  }
  if (!checked) {
    form.roles = form.roles.filter((item) => item !== role);
  }
}

async function onSubmit(): Promise<void> {
  error.value = '';

  const schema =
    authMode === 'dev-jwt'
      ? baseSchema.extend({ token: z.string().min(10) })
      : baseSchema.extend({ token: z.string().optional().default('oidc-session') });

  const parsed = schema.safeParse(form);
  if (!parsed.success) {
    error.value = parsed.error.issues[0]?.message ?? t('errors.validationDefault');
    return;
  }

  try {
    const provider = authMode === 'oidc' ? oidcProvider : devJwtProvider;
    const session = await provider.login({
      token: parsed.data.token,
      orgId: parsed.data.orgId,
      userId: parsed.data.userId,
      roles: parsed.data.roles,
      locale: parsed.data.locale,
    });

    auth.setSession(session);
    locale.value = session.locale;
    localStorage.setItem('agentic-locale', session.locale);
    toast.success(t('auth.loginSuccess'));
    await router.push('/dashboard');
  } catch (submissionError) {
    error.value = submissionError instanceof Error ? submissionError.message : t('errors.unknown');
  }
}
</script>
