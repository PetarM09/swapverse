import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // the core service, see compose.yaml
    proxy: { '/api': 'http://localhost:8090' },
  },
  test: {
    include: ['src/**/*.test.{ts,tsx}', '../../packages/**/*.test.ts'],
  },
});
