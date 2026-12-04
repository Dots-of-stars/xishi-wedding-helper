import { defineConfig } from '@playwright/test';

const localChannel = process.platform === 'win32' && !process.env.CI
    ? 'msedge'
    : undefined;

export default defineConfig({
    testDir: './e2e',
    timeout: 30000,
    fullyParallel: true,
    workers: process.env.CI ? 2 : 1,
    forbidOnly: Boolean(process.env.CI),
    retries: process.env.CI ? 2 : 0,
    reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
    use: {
        baseURL: 'http://127.0.0.1:4174',
        channel: localChannel,
        trace: 'retain-on-failure',
        screenshot: 'only-on-failure'
    },
    webServer: {
        command: 'npm run build && npm run preview -- --host 127.0.0.1 --port 4174',
        url: 'http://127.0.0.1:4174',
        reuseExistingServer: !process.env.CI,
        timeout: 30000
    }
});
