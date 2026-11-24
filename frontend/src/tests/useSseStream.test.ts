import { createApp, defineComponent, h } from 'vue';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { authenticatedFetch } from '../api/client';
import { useSseStream } from '../composables/useSseStream';

vi.mock('../api/client', () => ({
    authenticatedFetch: vi.fn()
}));

function streamResponse(chunks: string[]): Response {
    const encoder = new TextEncoder();
    return new Response(new ReadableStream({
        start(controller) {
            chunks.forEach((chunk) => controller.enqueue(encoder.encode(chunk)));
            controller.close();
        }
    }), {
        status: 200,
        headers: { 'Content-Type': 'text/event-stream' }
    });
}

function mountStream() {
    let stream!: ReturnType<typeof useSseStream>;
    const root = document.createElement('div');
    const app = createApp(defineComponent({
        setup() {
            stream = useSseStream();
            return () => h('div');
        }
    }));
    app.mount(root);
    return {
        stream,
        unmount: () => app.unmount()
    };
}

describe('useSseStream', () => {
    beforeEach(() => {
        vi.mocked(authenticatedFetch).mockReset();
    });

    it('parses split token frames and batches them into one update', async () => {
        vi.mocked(authenticatedFetch).mockResolvedValue(streamResponse([
            'event: token\ndata: 你好',
            '世界\n\n:heartbeat\n\n'
        ]));
        const mounted = mountStream();
        const batches: string[] = [];

        const completed = await mounted.stream.start({
            url: '/stream',
            body: { message: 'hello' },
            onBatch: (text) => batches.push(text)
        });

        expect(completed).toBe(true);
        expect(batches).toEqual(['你好世界']);
        const options = vi.mocked(authenticatedFetch).mock.calls[0][1];
        expect((options?.headers as Headers).get('Accept')).toBe('text/event-stream');
        mounted.unmount();
    });

    it('turns event:error into a rejected request', async () => {
        vi.mocked(authenticatedFetch).mockResolvedValue(streamResponse([
            'event: error\ndata: 上游不可用\n\n'
        ]));
        const mounted = mountStream();

        await expect(mounted.stream.start({
            url: '/stream',
            body: {},
            onBatch: vi.fn()
        })).rejects.toThrow('上游不可用');
        mounted.unmount();
    });
});
