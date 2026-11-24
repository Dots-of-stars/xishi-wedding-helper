interface SseStreamError extends Error {
    retryable?: boolean;
    status?: number;
}

interface SseClientBridge {
    stream(
        url: string,
        options: RequestInit,
        handlers: {
            onToken?: (text: string, eventId?: string | null) => void;
            onEvent?: (eventName: string, data: string, eventId?: string | null) => void;
            idleTimeoutMs?: number;
            fetcher?: (
                input: RequestInfo | URL,
                init?: RequestInit
            ) => Promise<Response>;
        }
    ): Promise<{ lastEventId?: string | null; retryAfterMs?: number | null }>;
}

interface Window {
    SseClient?: SseClientBridge;
}
