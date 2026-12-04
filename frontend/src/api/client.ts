import type { ApiEnvelope } from '../types/api';

interface AuthAdapter {
    getAccessToken(): string | null;
    refresh(): Promise<string | null>;
    onUnauthorized(): void;
}

interface RequestOptions extends Omit<RequestInit, 'body'> {
    body?: unknown;
    auth?: boolean;
    retryOnUnauthorized?: boolean;
    timeoutMs?: number;
}

let authAdapter: AuthAdapter | null = null;

export class ApiError extends Error {
    readonly status: number;
    readonly code: number;

    constructor(message: string, status = 0, code = status) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.code = code;
    }
}

export function configureAuthAdapter(adapter: AuthAdapter): void {
    authAdapter = adapter;
}

function isEnvelope(value: unknown): value is ApiEnvelope<unknown> {
    return Boolean(
        value
        && typeof value === 'object'
        && Object.prototype.hasOwnProperty.call(value, 'code')
        && Object.prototype.hasOwnProperty.call(value, 'message')
    );
}

async function parseResponse<T>(response: Response): Promise<T> {
    if (response.status === 204) {
        return undefined as T;
    }

    const text = await response.text();
    let body: unknown = null;
    if (text) {
        try {
            body = JSON.parse(text);
        } catch {
            if (!response.ok && response.status >= 500) {
                throw new ApiError(
                    '服务暂时不可用，请稍后重试',
                    response.status
                );
            }
            if (!response.ok) {
                throw new ApiError(
                    `请求失败（HTTP ${response.status}）`,
                    response.status
                );
            }
            throw new ApiError(
                '服务入口返回了异常页面，请刷新后重试',
                response.status
            );
        }
    }

    if (!response.ok) {
        const message = isEnvelope(body) ? body.message : `请求失败（HTTP ${response.status}）`;
        const code = isEnvelope(body) ? body.code : response.status;
        throw new ApiError(message, response.status, code);
    }

    if (isEnvelope(body)) {
        if (body.code >= 400) {
            throw new ApiError(body.message, body.code, body.code);
        }
        return body.data as T;
    }
    return body as T;
}

async function executeFetch(
    path: string,
    options: RequestOptions,
    token: string | null
): Promise<Response> {
    const {
        auth: ignoredAuth,
        retryOnUnauthorized: ignoredRetry,
        timeoutMs = 15000,
        body,
        headers: inputHeaders,
        signal,
        ...fetchOptions
    } = options;
    void ignoredAuth;
    void ignoredRetry;

    const headers = new Headers(inputHeaders || {});
    if (!headers.has('Accept')) {
        headers.set('Accept', 'application/json');
    }

    let requestBody: BodyInit | undefined;
    if (body instanceof FormData || body instanceof Blob || typeof body === 'string') {
        requestBody = body;
    } else if (body !== undefined && body !== null) {
        headers.set('Content-Type', 'application/json');
        requestBody = JSON.stringify(body);
    }

    if (token) {
        headers.set('Authorization', `Bearer ${token}`);
    }

    const controller = new AbortController();
    const timeout = window.setTimeout(() => controller.abort(), timeoutMs);
    const abortFromCaller = () => controller.abort();
    if (signal) {
        if (signal.aborted) {
            controller.abort();
        } else {
            signal.addEventListener('abort', abortFromCaller, { once: true });
        }
    }

    try {
        return await fetch(path, {
            ...fetchOptions,
            body: requestBody,
            headers,
            credentials: 'same-origin',
            signal: controller.signal
        });
    } catch (error) {
        if (error instanceof DOMException && error.name === 'AbortError') {
            throw new ApiError('请求超时，请稍后重试');
        }
        throw new ApiError('网络连接失败，请检查后重试');
    } finally {
        window.clearTimeout(timeout);
        signal?.removeEventListener('abort', abortFromCaller);
    }
}

export async function request<T>(
    path: string,
    options: RequestOptions = {}
): Promise<T> {
    const response = options.auth === false
        ? await executeFetch(path, options, null)
        : await authenticatedFetch(path, options);
    return parseResponse<T>(response);
}

export async function authenticatedFetch(
    input: RequestInfo | URL,
    options: RequestOptions = {},
    allowRetry = options.retryOnUnauthorized !== false
): Promise<Response> {
    const path = typeof input === 'string'
        ? input
        : input instanceof URL
            ? input.toString()
            : input.url;
    let token = authAdapter?.getAccessToken() || null;
    if (!token) {
        token = await authAdapter?.refresh() || null;
    }
    if (!token) {
        authAdapter?.onUnauthorized();
        return new Response(
            JSON.stringify({
                code: 401,
                message: '登录已失效，请重新登录',
                data: null
            }),
            {
                status: 401,
                headers: { 'Content-Type': 'application/json' }
            }
        );
    }

    const response = await executeFetch(path, options, token);
    if (response.status === 401 && allowRetry) {
        const refreshedToken = await authAdapter?.refresh() || null;
        if (refreshedToken) {
            return authenticatedFetch(path, options, false);
        }
        authAdapter?.onUnauthorized();
    }
    return response;
}
