import { expect, test } from '@playwright/test';
import {
    envelope,
    mockPublicCouple
} from './api-mocks';

test('switching accounts resets workspace without a browser refresh', async ({ page }) => {
    await mockPublicCouple(page);
    let currentRole: 'GROOM' | 'BRIDE' = 'GROOM';

    await page.route('**/api/auth/login', async (route) => {
        const payload = route.request().postDataJSON() as { username: string };
        currentRole = payload.username === 'bride' ? 'BRIDE' : 'GROOM';
        const displayName = currentRole === 'BRIDE' ? '新娘' : '新郎';
        return route.fulfill({
            json: envelope({
                token: `${currentRole.toLowerCase()}-token`,
                username: payload.username,
                role: currentRole,
                displayName,
                customRole: null,
                expiresIn: 900
            })
        });
    });
    await page.route('**/api/auth/session', (route) => route.fulfill({
        json: envelope({
            memberId: currentRole === 'BRIDE' ? 2 : 1,
            username: currentRole.toLowerCase(),
            role: currentRole,
            displayName: currentRole === 'BRIDE' ? '新娘' : '新郎',
            customRole: null,
            accessTokenExpiresAt: '2026-11-25T12:15:00Z'
        })
    }));
    await page.route('**/api/tasks', (route) => {
        const authorization = route.request().headers().authorization || '';
        const tasks = authorization.includes('groom-token')
            ? [{
                id: 1,
                title: '新郎账号旧任务',
                ownerName: '新郎',
                ownerMemberId: 1,
                status: 'TODO'
            }]
            : [];
        return route.fulfill({ json: envelope(tasks) });
    });
    await page.route('**/api/auth/logout', (route) => route.fulfill({
        json: envelope({ message: '已退出登录' })
    }));
    await page.route(/\/api\/tasks\/count(?:\?.*)?$/, (route) => route.fulfill({
        json: envelope({ count: currentRole === 'BRIDE' ? 0 : 1 })
    }));

    await page.goto('/select-role');
    await page.locator('button[data-role="GROOM"]').click();
    await page.locator('#vue-login-password').fill('888888');
    await page.getByRole('button', { name: '登录并进入工作台' }).click();
    await expect(page.getByText('新郎账号旧任务')).toBeVisible();
    await expect(page.locator('.vue-dashboard')).toHaveClass(/is-groom-bg/);

    await page.getByRole('button', { name: '退出登录' }).click();
    await expect(page).toHaveURL(/\/select-role$/);

    await page.locator('button[data-role="BRIDE"]').click();
    await page.locator('#vue-login-password').fill('888888');
    await page.getByRole('button', { name: '登录并进入工作台' }).click();

    await expect(page).toHaveURL(/\/dashboard\/home$/);
    await expect(page.getByText('新郎账号旧任务')).toHaveCount(0);
    await expect(page.locator('.vue-dashboard')).toHaveClass(/is-bride-bg/);
});
