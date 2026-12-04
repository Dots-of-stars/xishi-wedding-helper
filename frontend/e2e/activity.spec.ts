import { expect, test } from '@playwright/test';
import {
    envelope,
    mockAuthenticatedProfile
} from './api-mocks';

test('family timeline loads recent events', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 2,
        username: 'bride',
        role: 'BRIDE',
        displayName: '新娘'
    });
    await page.route('**/api/activity?limit=20', (route) => route.fulfill({
        json: envelope([
            {
                id: 1,
                actorName: '新郎',
                action: 'TASK_COMPLETED',
                summary: '完成了任务「买喜糖」',
                createdAt: '2026-11-24T12:00:00'
            }
        ])
    }));

    await page.goto('/dashboard/activity');

    await expect(page.getByRole('heading', { name: '家庭动态', level: 2 })).toBeVisible();
    await expect(page.getByText('完成了任务「买喜糖」')).toBeVisible();
});
