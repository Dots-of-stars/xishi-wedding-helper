import { expect, test } from '@playwright/test';
import {
    envelope,
    mockEmptyTasks,
    mockPublicCouple
} from './api-mocks';

test('groom can log in and enter the task workspace', async ({ page }) => {
    await mockPublicCouple(page);
    await page.route('**/api/auth/login', (route) => route.fulfill({
        json: envelope({
            token: 'access-token',
            username: 'groom',
            role: 'GROOM',
            displayName: '新郎',
            customRole: null,
            expiresIn: 900
        })
    }));
    await page.route('**/api/auth/session', (route) => route.fulfill({
        json: envelope({
            memberId: 1,
            username: 'groom',
            role: 'GROOM',
            displayName: '新郎',
            customRole: null,
            accessTokenExpiresAt: '2026-11-24T12:15:00Z'
        })
    }));
    await mockEmptyTasks(page);

    await page.goto('/select-role');
    await page.locator('button[data-role="GROOM"]').click();
    await expect(page.locator('dialog[open]')).toBeVisible();
    await page.locator('#vue-login-password').fill('888888');
    await page.getByRole('button', { name: '登录并进入工作台' }).click();

    await expect(page).toHaveURL(/\/dashboard\/home$/);
    await expect(page.getByRole('heading', { name: '今日待办', level: 2 })).toBeVisible();
    await page.getByRole('link', { name: '查看全部' }).click();
    await expect(page).toHaveURL(/\/dashboard\/tasks$/);
    await expect(page.getByText('全部任务')).toBeVisible();
    await page.getByRole('button', { name: '新增任务' }).click();
    await expect(page.getByRole('button', { name: '语音' })).toBeVisible();
    expect(await page.evaluate(() => localStorage.getItem('authToken'))).toBeNull();
});
