import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { getRecentActivity } from '../api/activity';
import { useActivityStore } from '../stores/activity';

vi.mock('../api/activity', () => ({
    getRecentActivity: vi.fn()
}));

describe('activity store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
    });

    it('loads recent family activity', async () => {
        vi.mocked(getRecentActivity).mockResolvedValue([
            {
                id: 1,
                actorName: '爸爸',
                action: 'GIFT_RECORDED',
                summary: '登记了一笔宾客礼金（金额已脱敏）',
                createdAt: '2026-11-24T12:00:00'
            }
        ]);
        const store = useActivityStore();

        await store.load();

        expect(store.records[0].actorName).toBe('爸爸');
        expect(store.loaded).toBe(true);
    });
});
