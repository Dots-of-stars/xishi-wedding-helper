import { expect, test } from '@playwright/test';
import {
    mockAuthenticatedProfile,
    mockEmptyTasks,
    mockPublicCouple
} from './api-mocks';

test('desktop welcome assistant stays inside the phone card', async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 900 });
    await mockPublicCouple(page);
    await page.goto('/');

    const phone = await page.locator('.welcome-phone').boundingBox();
    const fab = await page.locator('.welcome-ai-fab').boundingBox();

    expect(phone).not.toBeNull();
    expect(fab).not.toBeNull();
    expect(fab!.x).toBeGreaterThanOrEqual(phone!.x);
    expect(fab!.x + fab!.width).toBeLessThanOrEqual(phone!.x + phone!.width);
    expect(fab!.y).toBeGreaterThanOrEqual(phone!.y);
    expect(fab!.y + fab!.height).toBeLessThanOrEqual(phone!.y + phone!.height);
});

test('phone identity page exposes a clear scroll cue', async ({ page }) => {
    await page.setViewportSize({ width: 430, height: 900 });
    await mockPublicCouple(page);
    await page.goto('/select-role');

    await expect(page.getByText('下滑查看更多身份')).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollHeight))
        .toBeGreaterThan(900);

    await page.locator('button[data-role="GROOM"]').click();
    const tabs = page.locator('.auth-tab');
    for (let index = 0; index < await tabs.count(); index += 1) {
        expect((await tabs.nth(index).boundingBox())!.height).toBeGreaterThanOrEqual(44);
    }
});

test('phone home keeps content clear of the dock and avoids duplicate greeting', async ({ page }) => {
    await page.setViewportSize({ width: 375, height: 667 });
    await mockAuthenticatedProfile(page, {
        memberId: 1,
        username: 'groom',
        role: 'GROOM',
        displayName: '新郎'
    });
    await mockEmptyTasks(page);
    await mockPublicCouple(page);

    await page.goto('/dashboard/home');

    await expect(page.locator('.vue-mobile-brand small')).toHaveText('新郎 · 共同筹备');
    const heading = page.locator('.home-greeting p');
    await expect(heading).toContainText('新郎');

    const lastCard = page.locator('.all-tasks-card');
    await lastCard.scrollIntoViewIfNeeded();
    const cardBox = await lastCard.boundingBox();
    const dockBox = await page.locator('.vue-mobile-dock').boundingBox();

    expect(cardBox).not.toBeNull();
    expect(dockBox).not.toBeNull();
    expect(cardBox!.y + cardBox!.height).toBeLessThanOrEqual(dockBox!.y);
});
