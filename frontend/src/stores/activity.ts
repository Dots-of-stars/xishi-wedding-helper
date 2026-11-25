import { ref } from 'vue';
import { defineStore } from 'pinia';
import { getRecentActivity } from '../api/activity';
import type { FamilyActivityRecord } from '../types/api';

export const useActivityStore = defineStore('activity', () => {
    const records = ref<FamilyActivityRecord[]>([]);
    const loading = ref(false);
    const loaded = ref(false);
    const error = ref('');

    async function load(): Promise<void> {
        loading.value = true;
        error.value = '';
        try {
            records.value = await getRecentActivity();
            loaded.value = true;
        } catch (loadError) {
            error.value = loadError instanceof Error ? loadError.message : '家庭动态加载失败';
        } finally {
            loading.value = false;
        }
    }

    function reset(): void {
        records.value = [];
        loading.value = false;
        loaded.value = false;
        error.value = '';
    }

    return {
        records,
        loading,
        loaded,
        error,
        load,
        reset
    };
});
