import { describe, expect, it, vi } from 'vitest';
import { createPacedText } from '../utils/pacedText';

describe('paced text', () => {
    it('reveals queued text progressively and finishes after the queue drains', async () => {
        vi.useFakeTimers();
        const updates: string[] = [];
        const paced = createPacedText({
            onUpdate: (text) => updates.push(text),
            baseDelayMs: 1,
            commaDelayMs: 1,
            sentenceDelayMs: 1,
            lineDelayMs: 1
        });

        paced.push('你好，世界。');
        const finished = paced.finish();
        await vi.advanceTimersByTimeAsync(20);
        await finished;

        expect(updates.length).toBeGreaterThan(1);
        expect(updates.at(-1)).toBe('你好，世界。');
        vi.useRealTimers();
    });

    it('flushes remaining text immediately when a stream fails', () => {
        vi.useFakeTimers();
        const updates: string[] = [];
        const paced = createPacedText({
            onUpdate: (text) => updates.push(text),
            baseDelayMs: 100
        });

        paced.push('已经生成的部分');
        const visible = paced.flush();

        expect(visible).toBe('已经生成的部分');
        expect(updates.at(-1)).toBe('已经生成的部分');
        vi.useRealTimers();
    });
});
