import { createApp, defineComponent, h } from 'vue';
import { describe, expect, it, vi } from 'vitest';
import { useVoiceInput } from '../composables/useVoiceInput';

class MockRecognition {
    static latest: MockRecognition;
    lang = '';
    interimResults = true;
    continuous = true;
    onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null = null;
    onerror: (() => void) | null = null;
    onend: (() => void) | null = null;
    start = vi.fn();
    stop = vi.fn();

    constructor() {
        MockRecognition.latest = this;
    }
}

describe('useVoiceInput', () => {
    it('returns recognized Chinese text', () => {
        Object.defineProperty(window, 'webkitSpeechRecognition', {
            configurable: true,
            value: MockRecognition
        });
        let voice!: ReturnType<typeof useVoiceInput>;
        const root = document.createElement('div');
        const app = createApp(defineComponent({
            setup() {
                voice = useVoiceInput();
                return () => h('div');
            }
        }));
        app.mount(root);
        const result = vi.fn();

        expect(voice.start(result)).toBe(true);
        MockRecognition.latest.onresult?.({
            results: [[{ transcript: '买二十条烟' }]]
        });

        expect(voice.listening.value).toBe(true);
        expect(result).toHaveBeenCalledWith('买二十条烟');
        MockRecognition.latest.onend?.();
        expect(voice.listening.value).toBe(false);
        app.unmount();
    });
});
