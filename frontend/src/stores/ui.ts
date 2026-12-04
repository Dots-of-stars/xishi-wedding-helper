import { ref, watch } from 'vue';
import { defineStore } from 'pinia';

const ELDER_MODE_KEY = 'wedding.elderMode';
const VISUAL_THEME_KEY = 'wedding.visualTheme';

export type VisualTheme = 'blush' | 'blue' | 'festive';

function readVisualTheme(): VisualTheme | null {
    const stored = localStorage.getItem(VISUAL_THEME_KEY);
    return stored === 'blush' || stored === 'blue' || stored === 'festive'
        ? stored
        : null;
}

export const useUiStore = defineStore('ui', () => {
    const elderMode = ref(localStorage.getItem(ELDER_MODE_KEY) === 'true');
    const themeOverride = ref<VisualTheme | null>(readVisualTheme());

    watch(elderMode, (enabled) => {
        localStorage.setItem(ELDER_MODE_KEY, String(enabled));
    });

    watch(themeOverride, (theme) => {
        if (theme) {
            localStorage.setItem(VISUAL_THEME_KEY, theme);
        } else {
            localStorage.removeItem(VISUAL_THEME_KEY);
        }
    });

    function toggleElderMode(): void {
        elderMode.value = !elderMode.value;
    }

    function setVisualTheme(theme: VisualTheme | null): void {
        themeOverride.value = theme;
    }

    return {
        elderMode,
        themeOverride,
        toggleElderMode,
        setVisualTheme
    };
});
