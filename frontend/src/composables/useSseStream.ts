import { onBeforeUnmount, ref } from 'vue';
import { authenticatedFetch } from '../api/client';

interface StreamRequest {
    url: string;
    method?: 'GET' | 'POST';
    headers?: HeadersInit;
    body?: unknown;
    onBatch: (text: string) => void;
    onRetry?: (attempt: number) => void;
    maxAttempts?: number;
    idleTimeoutMs?: number;
}

interface StreamFailure extends Error {
    retryable?: boolean;
    status?: number;
}

export function useSseStream() {
    const streaming = ref(false);
    let activeController: AbortController | null = null;
    let activeFrame: number | null = null;
    let pendingText = '';
    let abortedManually = false;

    function flush(onBatch: (text: string) => void): void {
        if (activeFrame !== null) {
            window.cancelAnimationFrame(activeFrame);
            activeFrame = null;
        }
        if (pendingText) {
            const text = pendingText;
            pendingText = '';
            onBatch(text);
        }
    }

    function queue(text: string, onBatch: (text: string) => void): void {
        if (!text) {
            return;
        }
        pendingText += text;
        if (activeFrame === null) {
            activeFrame = window.requestAnimationFrame(() => {
                activeFrame = null;
                flush(onBatch);
            });
        }
    }

    function parseFrame(
        frame: string,
        onToken: (text: string) => void
    ): void {
        let eventName = 'message';
        const dataLines: string[] = [];
        for (const line of frame.split(/\r?\n/)) {
            if (!line || line.startsWith(':')) {
                continue;
            }
            const separator = line.indexOf(':');
            const field = separator < 0 ? line : line.slice(0, separator);
            let value = separator < 0 ? '' : line.slice(separator + 1);
            if (value.startsWith(' ')) {
                value = value.slice(1);
            }
            if (field === 'event') {
                eventName = value;
            } else if (field === 'data') {
                dataLines.push(value);
            }
        }
        if (dataLines.length === 0) {
            return;
        }
        const data = dataLines.join('\n');
        if (eventName === 'error') {
            const serverError = new Error(data || 'AI 服务暂时不可用') as StreamFailure;
            serverError.retryable = false;
            throw serverError;
        }
        if (eventName === 'token' || eventName === 'message') {
            onToken(data);
        }
    }

    async function consumeResponse(
        response: Response,
        onBatch: (text: string) => void,
        idleTimeoutMs: number,
        controller: AbortController
    ): Promise<void> {
        if (!response.body) {
            throw new Error('当前浏览器不支持流式响应');
        }

        const reader = response.body.getReader();
        const decoder = new TextDecoder('utf-8');
        let buffer = '';
        let idleTimer = 0;
        let timedOut = false;

        const resetIdleTimer = () => {
            window.clearTimeout(idleTimer);
            idleTimer = window.setTimeout(() => {
                timedOut = true;
                controller.abort();
            }, idleTimeoutMs);
        };

        resetIdleTimer();
        try {
            while (true) {
                const result = await reader.read();
                if (result.done) {
                    break;
                }
                resetIdleTimer();
                buffer += decoder.decode(result.value, { stream: true });
                let boundary = buffer.match(/\r?\n\r?\n/);
                while (boundary?.index !== undefined) {
                    const frame = buffer.slice(0, boundary.index);
                    buffer = buffer.slice(boundary.index + boundary[0].length);
                    parseFrame(frame, (text) => queue(text, onBatch));
                    boundary = buffer.match(/\r?\n\r?\n/);
                }
            }
            buffer += decoder.decode();
            if (buffer.trim()) {
                parseFrame(buffer, (text) => queue(text, onBatch));
            }
            flush(onBatch);
        } catch (error) {
            if (timedOut) {
                const timeoutError = new Error('等待 AI 回复超时') as StreamFailure;
                timeoutError.retryable = true;
                throw timeoutError;
            }
            throw error;
        } finally {
            window.clearTimeout(idleTimer);
            reader.releaseLock();
        }
    }

    async function start(request: StreamRequest): Promise<boolean> {
        if (streaming.value) {
            return false;
        }
        streaming.value = true;
        abortedManually = false;
        const maxAttempts = request.maxAttempts || 3;

        try {
            for (let attempt = 0; attempt < maxAttempts; attempt += 1) {
                if (attempt > 0) {
                    request.onRetry?.(attempt);
                    await new Promise((resolve) => {
                        window.setTimeout(resolve, 1000 * 2 ** (attempt - 1));
                    });
                }

                const controller = new AbortController();
                activeController = controller;
                const headers = new Headers(request.headers || {});
                headers.set('Accept', 'text/event-stream');
                try {
                    const response = await authenticatedFetch(request.url, {
                        method: request.method || 'POST',
                        headers,
                        body: request.body,
                        signal: controller.signal
                    });
                    if (!response.ok) {
                        let message = '流式请求失败';
                        try {
                            const body = await response.json();
                            message = body?.message || body?.data?.message || message;
                        } catch {
                            // Keep the HTTP fallback message.
                        }
                        const httpError = new Error(message) as StreamFailure;
                        httpError.status = response.status;
                        httpError.retryable = response.status >= 500;
                        throw httpError;
                    }
                    await consumeResponse(
                        response,
                        request.onBatch,
                        request.idleTimeoutMs || 45000,
                        controller
                    );
                    return true;
                } catch (error) {
                    if (abortedManually) {
                        return false;
                    }
                    const streamError = error as StreamFailure;
                    if (
                        streamError.retryable === false
                        || attempt === maxAttempts - 1
                    ) {
                        throw streamError;
                    }
                } finally {
                    if (activeController === controller) {
                        activeController = null;
                    }
                }
            }
            return false;
        } finally {
            streaming.value = false;
        }
    }

    function abort(): void {
        abortedManually = true;
        activeController?.abort();
        activeController = null;
        if (activeFrame !== null) {
            window.cancelAnimationFrame(activeFrame);
            activeFrame = null;
        }
        pendingText = '';
    }

    onBeforeUnmount(abort);

    return {
        streaming,
        start,
        abort
    };
}
