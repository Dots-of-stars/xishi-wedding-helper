import { nextTick } from 'vue';
import { beforeEach, describe, expect, it } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { useUiStore } from '../stores/ui';

describe('UI store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
    });

    it('persists elder mode', async () => {
        const store = useUiStore();
        expect(store.elderMode).toBe(false);

        store.toggleElderMode();
        await nextTick();

        expect(store.elderMode).toBe(true);
        expect(localStorage.getItem('wedding.elderMode')).toBe('true');
    });
});
