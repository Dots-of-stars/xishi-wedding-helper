import { expect, test } from '@playwright/test';
import {
    envelope,
    mockAuthenticatedProfile,
    mockEmptyTasks
} from './api-mocks';

test('father can open the gift ledger', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 3,
        username: 'father',
        role: 'FATHER',
        displayName: '爸爸'
    });
    await mockEmptyTasks(page);
    await page.route('**/api/games', (route) => route.fulfill({
        json: envelope([])
    }));
    await page.route('**/api/gifts', (route) => route.fulfill({
        json: envelope({
            records: [],
            total: 0,
            count: 0
        })
    }));

    await page.goto('/dashboard/gifts');

    await expect(page).toHaveURL(/\/dashboard\/gifts$/);
    await expect(page.getByText('累计礼金总额')).toBeVisible();
});

test('non-parent role is redirected away from gift ledger', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 5,
        username: 'sibling',
        role: 'SIBLING',
        displayName: '二哥'
    });
    await mockEmptyTasks(page);

    await page.goto('/dashboard/gifts');

    await expect(page).toHaveURL(/\/dashboard\/tasks$/);
    await expect(page.getByText('全部任务')).toBeVisible();
});
