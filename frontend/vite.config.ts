import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import tailwindcss from '@tailwindcss/vite';
import { fileURLToPath, URL } from 'node:url';

export default defineConfig({
  plugins: [vue(), tailwindcss()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: true,
    port: 5173,
    proxy: {
      '/graphql': {
        target: process.env.VITE_BACKEND_URL ?? 'http://localhost:18080',
        changeOrigin: true,
      },
      '/actuator': {
        target: process.env.VITE_BACKEND_URL ?? 'http://localhost:18080',
        changeOrigin: true,
      },
    },
  },
});
