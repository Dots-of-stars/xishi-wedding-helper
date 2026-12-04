import { expect, test } from '@playwright/test';
import {
    mockPublicCouple,
    mockUnauthenticated
} from './api-mocks';

test('welcome enters role selection without a full document reload', async ({ page }) => {
    await mockPublicCouple(page);
    await page.goto('/');
    await expect(page.locator('.welcome-title')).toBeVisible();
    await page.locator('.welcome-ai-fab').click({ force: true });
    await expect(page.getByRole('button', { name: '婚礼当天流程怎么安排？' })).toBeVisible();
    await page.locator('.welcome-chat-close').click();
    await expect(page.locator('#welcome-chat-panel')).toHaveCount(0);

    await page.locator('.joy-gate').click({ force: true });

    await expect(page).toHaveURL(/\/select-role$/);
    await expect(page.getByText('核心新人')).toBeVisible();
    expect(await page.evaluate(
        () => performance.getEntriesByType('navigation').length
    )).toBe(1);
});

test('unauthenticated dashboard returns to role selection', async ({ page }) => {
    await mockPublicCouple(page);
    await mockUnauthenticated(page);

    await page.goto('/dashboard');

    await expect(page).toHaveURL(/\/select-role\?redirect=/);
    await expect(page.getByRole('heading', { name: '欢迎囍归' })).toBeVisible();
});
