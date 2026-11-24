import { nextTick, ref } from 'vue';
import { describe, expect, it } from 'vitest';
import { useSmartScroll } from '../composables/useSmartScroll';

describe('useSmartScroll', () => {
    it('only pins while the user is near the bottom', async () => {
        const element = document.createElement('div');
        Object.defineProperties(element, {
            clientHeight: { value: 100, configurable: true },
            scrollHeight: { value: 500, configurable: true },
            scrollTop: { value: 150, writable: true, configurable: true }
        });
        const elementRef = ref<HTMLElement | null>(element);
        const scroll = useSmartScroll(elementRef);

        scroll.handleScroll();
        expect(scroll.pinnedToBottom.value).toBe(false);
        expect(scroll.showJumpButton.value).toBe(true);

        element.scrollTop = 390;
        scroll.handleScroll();
        expect(scroll.pinnedToBottom.value).toBe(true);

        await scroll.scrollToLatest(true);
        await nextTick();
        expect(element.scrollTop).toBe(500);
    });
});
