import { defineConfig, devices } from '@playwright/test';

/** Runs against the started platform: docker compose up --build --wait */
export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  forbidOnly: Boolean(process.env.CI),
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  expect: { timeout: 7_000 },
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:8089',
    actionTimeout: 7_000,
    locale: 'sr-Latn-RS',
    timezoneId: 'Europe/Belgrade',
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    contextOptions: { reducedMotion: 'reduce' },
  },
  projects: [
    { name: 'computer', use: { browserName: 'chromium', viewport: { width: 1440, height: 900 } } },
    { name: 'phone', use: { ...devices['Pixel 7'], viewport: { width: 390, height: 844 } } },
  ],
});
