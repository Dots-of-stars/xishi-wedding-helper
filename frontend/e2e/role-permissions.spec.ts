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
            records: [
                {
                    id: 1,
                    guestName: '李阿姨',
                    amount: 888,
                    relation: '邻居',
                    createdAt: '2026-11-24T12:00:00'
                }
            ],
            total: 888,
            count: 1
        })
    }));

    await page.goto('/dashboard/gifts');

    await expect(page).toHaveURL(/\/dashboard\/gifts$/);
    await expect(page.getByText('累计礼金总额')).toBeVisible();
    const download = page.waitForEvent('download');
    await page.getByRole('button', { name: '导出 CSV' }).click();
    await expect((await download).suggestedFilename()).toMatch(/^礼金账本-.*\.csv$/);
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
