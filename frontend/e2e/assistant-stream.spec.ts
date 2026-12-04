import { expect, test } from '@playwright/test';
import {
    mockAuthenticatedProfile,
    mockEmptyTasks
} from './api-mocks';

test('assistant reveals a burst SSE response progressively', async ({ page }) => {
    await mockAuthenticatedProfile(page, {
        memberId: 1,
        username: 'groom',
        role: 'GROOM',
        displayName: '新郎'
    });
    await mockEmptyTasks(page);

    const fullText = [
        '这是测试逐字输出的完整回复，',
        '网络会在同一时间返回这一整段文字，',
        '但是界面仍然需要按照稳定节奏逐字展示。',
        '这样用户能够清楚看到回答正在生成，',
        '也方便演示和中途断开网络进行测试。'
    ].join('');

    await page.route('**/api/ai/agent/stream?*', (route) => route.fulfill({
        status: 200,
        headers: { 'Content-Type': 'text/event-stream' },
        body: `event: token\ndata: ${fullText}\n\n`
    }));

    await page.goto('/dashboard/tasks');
    await page.getByRole('button', { name: '打开智能助手', exact: true }).click();
    const input = page.getByPlaceholder('问任务、流程，或让小助手帮忙...');
    await input.fill('测试打字机');
    await input.press('Enter');

    const reply = page.locator('.assistant-messages article.assistant').last();
    await expect.poll(async () => (await reply.innerText()).length).toBeGreaterThan(0);
    expect((await reply.innerText()).length).toBeLessThan(fullText.length);

    await expect.poll(
        async () => (await reply.innerText()).length,
        { timeout: 15000 }
    ).toBe(fullText.length);
});
