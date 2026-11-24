import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { createGift, getGiftLedger } from '../api/gifts';
import { useGiftStore } from '../stores/gifts';

vi.mock('../api/gifts', () => ({
    getGiftLedger: vi.fn(),
    createGift: vi.fn()
}));

describe('gift store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
        vi.mocked(getGiftLedger).mockResolvedValue({
            records: [],
            total: 0,
            count: 0
        });
    });

    it('inserts a new gift and updates totals', async () => {
        vi.mocked(createGift).mockResolvedValue({
            id: 9,
            guestName: '李阿姨',
            amount: 888,
            relation: '邻居',
            createdAt: '2026-11-24T12:00:00'
        });
        const store = useGiftStore();
        await store.load();

        await store.add({
            guestName: '李阿姨',
            amount: 888,
            relation: '邻居'
        });

        expect(store.records[0].guestName).toBe('李阿姨');
        expect(store.total).toBe(888);
        expect(store.count).toBe(1);
    });
});
