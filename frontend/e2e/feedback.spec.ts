import { expect, test } from '@playwright/test';
import {
    envelope,
    mockAuthenticatedProfile,
    mockEmptyTasks
} from './api-mocks';

test('member can submit feedback from the workspace', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 5,
        username: 'sibling',
        role: 'SIBLING',
        displayName: '二哥'
    });
    await mockEmptyTasks(page);
    let submitted: unknown = null;
    await page.route('**/api/feedback', async (route) => {
        if (route.request().method() === 'POST') {
            submitted = route.request().postDataJSON();
            return route.fulfill({
                json: envelope({
                    id: 1,
                    actorName: '二哥',
                    role: 'SIBLING',
                    page: '/dashboard/tasks',
                    rating: 4,
                    message: '希望倒计时更醒目',
                    createdAt: '2026-11-24T12:00:00'
                })
            });
        }
        return route.continue();
    });

    await page.goto('/dashboard/tasks');
    await page.getByRole('button', { name: '意见反馈' }).click();
    await page.getByRole('button', { name: '4 分' }).click();
    await page.locator('.feedback-dialog textarea').fill('希望倒计时更醒目');
    await page.getByRole('button', { name: '提交反馈' }).click();

    await expect(page.getByText('感谢反馈，我们已经收到')).toBeVisible();
    expect(submitted).toMatchObject({
        page: '/dashboard/tasks',
        rating: 4,
        message: '希望倒计时更醒目'
    });
});

test('feedback remains editable after the mobile drawer closes', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 5,
        username: 'sibling',
        role: 'SIBLING',
        displayName: '二哥'
    });
    await mockEmptyTasks(page);
    await page.setViewportSize({ width: 375, height: 667 });

    await page.goto('/dashboard/tasks');
    await page.getByRole('button', { name: '打开导航菜单' }).click();
    await page.getByRole('button', { name: '意见反馈' }).click();

    const textarea = page.locator('.feedback-dialog textarea');
    await expect(textarea).toBeVisible();
    await textarea.fill('手机端可以正常输入反馈');
    await expect(textarea).toHaveValue('手机端可以正常输入反馈');
});

test('host can review submitted feedback', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 9,
        username: 'host',
        role: 'HOST',
        displayName: '管理员'
    });
    await page.route('**/api/feedback?limit=50', (route) => route.fulfill({
        json: envelope([
            {
                id: 2,
                actorName: '妈妈',
                role: 'MOTHER',
                page: '/dashboard/gifts',
                rating: 5,
                message: '礼金账本很好用',
                createdAt: '2026-11-24T12:00:00'
            }
        ])
    }));

    await page.goto('/dashboard/feedback');

    await expect(page.getByRole('heading', { name: '用户反馈', level: 2 })).toBeVisible();
    await expect(page.getByText('礼金账本很好用')).toBeVisible();
});

test('host feedback navigation has one active menu item', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 9,
        username: 'host',
        role: 'HOST',
        displayName: '管理员'
    });
    await mockEmptyTasks(page);
    await page.route('**/api/activity?limit=20', (route) => route.fulfill({
        json: envelope([])
    }));
    await page.route('**/api/feedback?limit=50', (route) => route.fulfill({
        json: envelope([])
    }));

    await page.goto('/dashboard/home');
    await page.getByRole('link', { name: /用户反馈/ }).click();

    await expect(page).toHaveURL(/\/dashboard\/feedback$/);
    await expect(page.getByRole('heading', { name: '用户反馈', level: 2 })).toBeVisible();
    await expect(page.locator('.vue-nav a.is-current')).toHaveCount(1);
    await expect(page.locator('.vue-nav a.is-current')).toContainText('用户反馈');
});
