import { ref, watch } from 'vue';
import { defineStore } from 'pinia';

const ELDER_MODE_KEY = 'wedding.elderMode';

export const useUiStore = defineStore('ui', () => {
    const elderMode = ref(localStorage.getItem(ELDER_MODE_KEY) === 'true');

    watch(elderMode, (enabled) => {
        localStorage.setItem(ELDER_MODE_KEY, String(enabled));
    });

    function toggleElderMode(): void {
        elderMode.value = !elderMode.value;
    }

    return {
        elderMode,
        toggleElderMode
    };
});
