<template>
  <SidebarProvider>
    <SidebarNav />
    <SidebarInset>
      <TopBar />
      <div class="flex flex-1 flex-col gap-4 p-4 md:p-6">
        <RouterView />
      </div>
    </SidebarInset>
  </SidebarProvider>
</template>

<script setup lang="ts">
import { SidebarInset, SidebarProvider } from '@/components/ui/sidebar';
import SidebarNav from '@/app/layout/SidebarNav.vue';
import TopBar from '@/app/layout/TopBar.vue';
</script>
