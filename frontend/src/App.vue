<template>
  <RouterView />
  <Toaster rich-colors close-button :duration="4500" />
</template>

<script setup lang="ts">
import { Toaster } from '@/components/ui/sonner';
</script>
