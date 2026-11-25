import { expect, test } from '@playwright/test';
import {
    envelope,
    mockAuthenticatedProfile,
    mockEmptyTasks
} from './api-mocks';

test('groom sidebar uses the silver-blue theme', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 1,
        username: 'groom',
        role: 'GROOM',
        displayName: '新郎'
    });
    await mockEmptyTasks(page);

    await page.goto('/dashboard/tasks');

    await expect(page.locator('.vue-dashboard')).toHaveClass(/is-groom-bg/);
    await expect(page.locator('.vue-sidebar')).toHaveCSS('color', 'rgb(238, 246, 255)');
});

test('bride sidebar uses the blush-rose theme', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 2,
        username: 'bride',
        role: 'BRIDE',
        displayName: '新娘'
    });
    await mockEmptyTasks(page);

    await page.goto('/dashboard/tasks');

    await expect(page.locator('.vue-dashboard')).toHaveClass(/is-bride-bg/);
    await expect(page.locator('.vue-sidebar')).toHaveCSS('color', 'rgb(103, 43, 61)');
});

test.describe('mobile navigation', () => {
    test.use({
        viewport: { width: 390, height: 844 },
        isMobile: true
    });

    test('sidebar is hidden until opened and closes after selection', async ({ page }) => {
        await mockAuthenticatedProfile(page, {
            memberId: 1,
            username: 'groom',
            role: 'GROOM',
            displayName: '新郎'
        });
        await mockEmptyTasks(page);
        await page.route('**/api/activity?limit=20', (route) => route.fulfill({
            json: envelope([])
        }));

        await page.goto('/dashboard/tasks');
        const sidebar = page.locator('.vue-sidebar');
        await expect(sidebar).not.toBeVisible();

        await page.getByRole('button', { name: '打开导航菜单' }).click();
        await expect(sidebar).toBeVisible();
        await expect(page.locator('.vue-mobile-overlay')).toHaveClass(/is-visible/);

        await page.getByRole('link', { name: /家庭动态/ }).click();
        await expect(page).toHaveURL(/\/dashboard\/activity$/);
        await expect(sidebar).not.toBeVisible();
    });
});
