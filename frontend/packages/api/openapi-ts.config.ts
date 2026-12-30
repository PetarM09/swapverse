import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
  input: './openapi.yaml',
  output: 'src/generated',
  plugins: ['@hey-api/client-fetch', '@tanstack/react-query', 'zod'],
});
