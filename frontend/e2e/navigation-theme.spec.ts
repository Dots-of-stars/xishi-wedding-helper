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

test('theme changes content and assistant colors', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 1,
        username: 'groom',
        role: 'GROOM',
        displayName: '新郎'
    });
    await mockEmptyTasks(page);
    await page.route('**/api/games', (route) => route.fulfill({
        json: envelope([{
            id: 1,
            name: '猜歌名',
            tags: '接亲,破冰',
            minPeople: 2,
            maxPeople: 20,
            durationMin: 15,
            props: '歌单',
            rules: '播放歌曲片段并抢答',
            isSafe: true
        }])
    }));

    await page.goto('/dashboard/games');

    const dashboard = page.locator('.vue-dashboard');
    const accent = page.locator('.game-intro span').first();
    await expect(dashboard).toHaveAttribute('data-theme', 'blue');
    const blueAccent = await accent.evaluate((element) => getComputedStyle(element).color);

    await page.getByRole('button', { name: '切换到暖粉主题' }).click();
    await expect(dashboard).toHaveAttribute('data-theme', 'blush');
    const blushAccent = await accent.evaluate((element) => getComputedStyle(element).color);
    expect(blushAccent).not.toBe(blueAccent);

    await page.getByRole('button', { name: '打开智能助手' }).click();
    const bubble = page.locator('.assistant-messages article.assistant').first();
    const typography = await bubble.evaluate((element) => {
        const style = getComputedStyle(element);
        return {
            fontSize: Number.parseFloat(style.fontSize),
            lineHeight: Number.parseFloat(style.lineHeight)
        };
    });
    expect(typography.lineHeight / typography.fontSize).toBeGreaterThanOrEqual(1.85);

    const avatarFill = await page.locator('.assistant-avatar-face')
        .evaluate((element) => getComputedStyle(element).fill);
    expect(avatarFill).toBe('rgb(217, 77, 112)');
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

    test('member can switch and persist the visual theme', async ({ page }) => {
        await mockAuthenticatedProfile(page, {
            memberId: 1,
            username: 'groom',
            role: 'GROOM',
            displayName: '新郎'
        });
        await mockEmptyTasks(page);

        await page.goto('/dashboard/home');
        await page.getByRole('button', { name: '打开导航菜单' }).click();
        await page.getByRole('button', { name: '切换到暖粉主题' }).click();

        const dashboard = page.locator('.vue-dashboard');
        await expect(dashboard).toHaveAttribute('data-theme', 'blush');
        expect(await page.evaluate(() => localStorage.getItem('wedding.visualTheme')))
            .toBe('blush');

        await page.reload();
        await expect(dashboard).toHaveAttribute('data-theme', 'blush');
    });
});
