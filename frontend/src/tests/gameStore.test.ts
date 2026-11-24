import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { getGames } from '../api/games';
import { useGameStore } from '../stores/games';

vi.mock('../api/games', () => ({
    getGames: vi.fn()
}));

describe('game store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
    });

    it('loads games once and exposes loaded state', async () => {
        vi.mocked(getGames).mockResolvedValue([
            {
                id: 1,
                name: '猜歌名',
                props: '音箱',
                rules: '播放前奏'
            }
        ]);
        const store = useGameStore();

        await store.load();

        expect(store.games[0].name).toBe('猜歌名');
        expect(store.loaded).toBe(true);
        expect(getGames).toHaveBeenCalledTimes(1);
    });
});
