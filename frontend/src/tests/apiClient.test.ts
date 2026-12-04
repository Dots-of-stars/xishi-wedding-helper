import { beforeEach, describe, expect, it, vi } from 'vitest';
import {
    authenticatedFetch,
    configureAuthAdapter,
    request
} from '../api/client';

function jsonResponse(body: unknown, status = 200): Response {
    return new Response(JSON.stringify(body), {
        status,
        headers: { 'Content-Type': 'application/json' }
    });
}

describe('API client', () => {
    beforeEach(() => {
        configureAuthAdapter({
            getAccessToken: () => 'token-1',
            refresh: vi.fn().mockResolvedValue('token-2'),
            onUnauthorized: vi.fn()
        });
    });

    it('unwraps the API envelope', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({
            code: 200,
            message: 'success',
            data: { count: 3 }
        })));

        await expect(request<{ count: number }>('/api/test')).resolves.toEqual({ count: 3 });
    });

    it('retries once after refreshing a 401', async () => {
        const fetchMock = vi.fn()
            .mockResolvedValueOnce(jsonResponse({
                code: 401,
                message: 'expired',
                data: null
            }, 401))
            .mockResolvedValueOnce(jsonResponse({
                code: 200,
                message: 'success',
                data: 'ok'
            }));
        vi.stubGlobal('fetch', fetchMock);

        await expect(request<string>('/api/test')).resolves.toBe('ok');
        expect(fetchMock).toHaveBeenCalledTimes(2);
    });

    it('preserves an explicit SSE Accept header', async () => {
        const fetchMock = vi.fn().mockResolvedValue(
            new Response('', { status: 200 })
        );
        vi.stubGlobal('fetch', fetchMock);

        await authenticatedFetch('/api/stream', {
            headers: { Accept: 'text/event-stream' }
        });

        const options = fetchMock.mock.calls[0][1] as RequestInit;
        expect((options.headers as Headers).get('Accept')).toBe('text/event-stream');
    });

    it('turns a gateway HTML error into a readable service message', async () => {
        vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(
            '<html><body>502 Bad Gateway</body></html>',
            {
                status: 502,
                headers: { 'Content-Type': 'text/html' }
            }
        )));

        await expect(request('/api/test')).rejects.toMatchObject({
            message: '服务暂时不可用，请稍后重试',
            status: 502
        });
    });
});
