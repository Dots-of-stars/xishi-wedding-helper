import { nextTick, ref, type Ref } from 'vue';

export function useSmartScroll(element: Ref<HTMLElement | null>) {
    const pinnedToBottom = ref(true);
    const showJumpButton = ref(false);
    const threshold = 72;

    function updatePinnedState(): void {
        const target = element.value;
        if (!target) {
            return;
        }
        const distance = target.scrollHeight - target.scrollTop - target.clientHeight;
        pinnedToBottom.value = distance <= threshold;
        showJumpButton.value = !pinnedToBottom.value;
    }

    async function scrollToLatest(force = false): Promise<void> {
        await nextTick();
        const target = element.value;
        if (!target || (!force && !pinnedToBottom.value)) {
            return;
        }
        target.scrollTop = target.scrollHeight;
        updatePinnedState();
    }

    function handleScroll(): void {
        updatePinnedState();
    }

    return {
        pinnedToBottom,
        showJumpButton,
        handleScroll,
        scrollToLatest
    };
}
