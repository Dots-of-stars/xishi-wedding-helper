import type { Page } from '@playwright/test';

export interface MockProfile {
    memberId: number;
    username: string;
    role: string;
    displayName: string;
    customRole?: string | null;
}

export function envelope<T>(data: T, code = 200, message = 'success') {
    return {
        code,
        message,
        data
    };
}

export async function mockPublicCouple(page: Page): Promise<void> {
    await page.route('**/api/public/couple', (route) => route.fulfill({
        json: envelope({
            groomName: '新郎',
            brideName: '新娘'
        })
    }));
}

export async function mockUnauthenticated(page: Page): Promise<void> {
    await page.route('**/api/auth/refresh', (route) => route.fulfill({
        status: 401,
        json: envelope(null, 401, '登录已失效，请重新登录')
    }));
}

export async function mockAuthenticatedProfile(
    page: Page,
    profile: MockProfile
): Promise<void> {
    const loginProfile = {
        token: 'e2e-access-token',
        username: profile.username,
        role: profile.role,
        displayName: profile.displayName,
        customRole: profile.customRole || null,
        expiresIn: 900
    };
    const sessionProfile = {
        ...profile,
        accessTokenExpiresAt: '2026-11-24T12:15:00Z'
    };

    await page.route('**/api/auth/refresh', (route) => route.fulfill({
        json: envelope(loginProfile)
    }));
    await page.route('**/api/auth/session', (route) => route.fulfill({
        json: envelope(sessionProfile)
    }));
    await page.route('**/api/public/couple', (route) => route.fulfill({
        json: envelope({
            groomName: '新郎',
            brideName: '新娘'
        })
    }));
    await page.route(/\/api\/tasks\/count(?:\?.*)?$/, (route) => route.fulfill({
        json: envelope({ count: 0 })
    }));
}

export async function mockEmptyTasks(page: Page): Promise<void> {
    await page.route(/\/api\/tasks(?:\/count)?(?:\?.*)?$/, (route) => {
        const path = new URL(route.request().url()).pathname;
        if (path.endsWith('/count')) {
            return route.fulfill({ json: envelope({ count: 0 }) });
        }
        if (route.request().method() === 'GET') {
            return route.fulfill({ json: envelope([]) });
        }
        return route.fulfill({
            status: 400,
            json: envelope(null, 400, 'Unexpected task request')
        });
    });
}
