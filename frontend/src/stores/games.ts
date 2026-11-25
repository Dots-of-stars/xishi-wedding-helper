import { ref } from 'vue';
import { defineStore } from 'pinia';
import { getGames } from '../api/games';
import type { GameItem } from '../types/api';

export const useGameStore = defineStore('games', () => {
    const games = ref<GameItem[]>([]);
    const loading = ref(false);
    const loaded = ref(false);
    const error = ref('');

    async function load(): Promise<void> {
        if (loading.value) {
            return;
        }
        loading.value = true;
        error.value = '';
        try {
            games.value = await getGames();
            loaded.value = true;
        } catch (loadError) {
            error.value = loadError instanceof Error ? loadError.message : '游戏加载失败';
        } finally {
            loading.value = false;
        }
    }

    function reset(): void {
        games.value = [];
        loading.value = false;
        loaded.value = false;
        error.value = '';
    }

    return {
        games,
        loading,
        loaded,
        error,
        load,
        reset
    };
});
