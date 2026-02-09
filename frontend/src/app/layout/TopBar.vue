<template>
  <header class="flex h-14 shrink-0 items-center gap-2 border-b bg-background/80 px-4">
    <SidebarTrigger />
    <Separator orientation="vertical" class="mr-1 h-4" />
    <Badge variant="secondary">corr: {{ correlationId || '-' }}</Badge>
    <Badge variant="outline" class="hidden md:inline-flex">org: {{ auth.session?.orgId ?? '-' }}</Badge>
    <Badge variant="outline" class="hidden md:inline-flex">user: {{ auth.session?.userId ?? '-' }}</Badge>
    <div class="ml-auto flex items-center gap-2">
      <Badge variant="outline" class="hidden lg:inline-flex">
        roles: {{ (auth.session?.roles ?? []).join(', ') || '-' }}
      </Badge>
      <Select v-model="localeModel">
        <SelectTrigger class="w-[120px]">
          <SelectValue :placeholder="t('auth.locale')" />
        </SelectTrigger>
        <SelectContent>
          <SelectItem value="tr">TR</SelectItem>
          <SelectItem value="en">EN</SelectItem>
        </SelectContent>
      </Select>
      <Button variant="secondary" size="sm" @click="downloadDiagnostics">
        <Download class="mr-1 h-4 w-4" />
        {{ t('app.exportDiagnostics') }}
      </Button>
      <Button variant="destructive" size="sm" @click="logout">
        <LogOut class="mr-1 h-4 w-4" />
        {{ t('app.logout') }}
      </Button>
    </div>
  </header>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { useI18n } from 'vue-i18n';
import { Download, LogOut } from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';
import { SidebarTrigger } from '@/components/ui/sidebar';
import { useAuthStore } from '@/lib/auth/authStore';
import { exportDiagnostics } from '@/lib/diagnostics/diagnostics';
import { getLatestCorrelationId } from '@/lib/graphql/apollo';

const auth = useAuthStore();
const router = useRouter();
const { t, locale } = useI18n();

const correlationId = computed(() => getLatestCorrelationId());

const localeModel = computed({
  get: () => locale.value,
  set: (value: string) => {
    locale.value = value as 'tr' | 'en';
    localStorage.setItem('agentic-locale', locale.value);
  },
});

function downloadDiagnostics(): void {
  const content = exportDiagnostics(auth.session);
  const blob = new Blob([content], { type: 'application/json' });
  const url = URL.createObjectURL(blob);
  const element = document.createElement('a');
  element.href = url;
  element.download = `diagnostics-${Date.now()}.json`;
  element.click();
  URL.revokeObjectURL(url);
}

function logout(): void {
  auth.setSession(null);
  router.push('/login');
}
</script>
