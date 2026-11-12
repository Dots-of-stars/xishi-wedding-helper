// 浏览器 Fetch API 下的 SSE 解析、空闲超时与重试辅助
(function () {
    var DEFAULT_IDLE_TIMEOUT_MS = 45000;

    async function readErrorMessage(response) {
        try {
            var body = await response.json();
            return body && (body.message || (body.data && body.data.message));
        } catch (error) {
            return null;
        }
    }

    async function stream(url, options, handlers) {
        var settings = handlers || {};
        var requestOptions = Object.assign({}, options || {});
        var headers = new Headers(requestOptions.headers || {});
        headers.set('Accept', 'text/event-stream');
        requestOptions.headers = headers;
        requestOptions.credentials = 'same-origin';

        var controller = new AbortController();
        requestOptions.signal = controller.signal;
        var idleTimeoutMs = settings.idleTimeoutMs || DEFAULT_IDLE_TIMEOUT_MS;
        var idleTimer = null;
        var timedOut = false;

        function resetIdleTimer() {
            window.clearTimeout(idleTimer);
            idleTimer = window.setTimeout(function () {
                timedOut = true;
                controller.abort();
            }, idleTimeoutMs);
        }

        resetIdleTimer();
        var fetcher = settings.fetcher || window.fetch.bind(window);
        try {
            var response = await fetcher(url, requestOptions);
            if (!response.ok) {
                var message = await readErrorMessage(response) || '流式请求失败';
                var httpError = new Error(message);
                httpError.status = response.status;
                httpError.retryable = response.status >= 500;
                throw httpError;
            }
            if (!response.body) {
                var unsupportedError = new Error('当前浏览器不支持流式响应');
                unsupportedError.retryable = false;
                throw unsupportedError;
            }

            var reader = response.body.getReader();
            var decoder = new TextDecoder('utf-8');
            var buffer = '';
            var eventName = 'message';
            var dataLines = [];
            var lastEventId = null;
            var retryAfterMs = null;

            function dispatchEvent() {
                if (dataLines.length === 0) {
                    eventName = 'message';
                    return;
                }
                var data = dataLines.join('\n');
                if (eventName === 'error') {
                    var serverError = new Error(data || 'AI 服务暂时不可用');
                    serverError.retryable = false;
                    throw serverError;
                }
                if ((eventName === 'token' || eventName === 'message') && settings.onToken) {
                    settings.onToken(data, lastEventId);
                }
                if (settings.onEvent) {
                    settings.onEvent(eventName, data, lastEventId);
                }
                eventName = 'message';
                dataLines = [];
            }

            function consumeBuffer() {
                while (true) {
                    var boundary = buffer.match(/\r?\n\r?\n/);
                    if (!boundary) {
                        return;
                    }
                    var frame = buffer.slice(0, boundary.index);
                    buffer = buffer.slice(boundary.index + boundary[0].length);
                    eventName = 'message';
                    dataLines = [];

                    frame.split(/\r?\n/).forEach(function (line) {
                        if (!line || line.charAt(0) === ':') {
                            return;
                        }
                        var separator = line.indexOf(':');
                        var field = separator === -1 ? line : line.slice(0, separator);
                        var value = separator === -1 ? '' : line.slice(separator + 1);
                        if (value.charAt(0) === ' ') {
                            value = value.slice(1);
                        }
                        if (field === 'event') {
                            eventName = value;
                        } else if (field === 'data') {
                            dataLines.push(value);
                        } else if (field === 'id') {
                            lastEventId = value;
                        } else if (field === 'retry') {
                            retryAfterMs = Number(value) || null;
                        }
                    });
                    dispatchEvent();
                }
            }

            try {
                while (true) {
                    var result = await reader.read();
                    if (result.done) {
                        break;
                    }
                    resetIdleTimer();
                    buffer += decoder.decode(result.value, { stream: true });
                    consumeBuffer();
                }
                buffer += decoder.decode();
                if (buffer.trim()) {
                    buffer += '\n\n';
                    consumeBuffer();
                }
                return { lastEventId: lastEventId, retryAfterMs: retryAfterMs };
            } finally {
                reader.releaseLock();
            }
        } catch (error) {
            if (timedOut) {
                var timeoutError = new Error('等待 AI 回复超时');
                timeoutError.retryable = true;
                throw timeoutError;
            }
            if (typeof error.retryable === 'undefined') {
                error.retryable = true;
            }
            throw error;
        } finally {
            window.clearTimeout(idleTimer);
        }
    }

    window.SseClient = { stream: stream };
})();
