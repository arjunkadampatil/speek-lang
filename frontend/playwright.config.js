import { defineConfig, devices } from '@playwright/test';

const jar = '../speek-api/target/speek-api-1.0.0.jar';

export default defineConfig({
  testDir: './e2e',
  timeout: 30_000,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: { baseURL: 'http://localhost:4173', channel: 'chrome', trace: 'retain-on-failure' },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'], channel: 'chrome' } },
    { name: 'mobile', use: { viewport: { width: 360, height: 760 }, isMobile: true, hasTouch: true, channel: 'chrome' } },
  ],
  webServer: [
    {
      command: `java -jar ${jar} --speek.sandbox.requests-per-minute=1000`,
      url: 'http://localhost:8080/api/health',
      reuseExistingServer: !process.env.CI,
      timeout: 90_000,
    },
    {
      command: 'npm run build && npm run preview',
      url: 'http://localhost:4173',
      reuseExistingServer: !process.env.CI,
      timeout: 120_000,
    },
  ],
});
