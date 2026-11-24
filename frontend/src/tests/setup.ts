import { afterEach, beforeEach, vi } from 'vitest';

class MediaQueryListMock implements Partial<MediaQueryList> {
    matches = false;
    media = '';
    onchange = null;

    addEventListener() {
        // No-op for tests that do not exercise media changes.
    }

    removeEventListener() {
        // No-op for tests that do not exercise media changes.
    }

    addListener() {
        // Legacy Safari fallback.
    }

    removeListener() {
        // Legacy Safari fallback.
    }

    dispatchEvent() {
        return true;
    }
}

Object.defineProperty(window, 'matchMedia', {
    writable: true,
    value: vi.fn().mockImplementation((query: string) => ({
        ...new MediaQueryListMock(),
        media: query
    }))
});

Object.defineProperty(window, 'requestAnimationFrame', {
    writable: true,
    value: (callback: FrameRequestCallback) => window.setTimeout(() => {
        callback(performance.now());
    }, 0)
});

Object.defineProperty(window, 'cancelAnimationFrame', {
    writable: true,
    value: (identifier: number) => window.clearTimeout(identifier)
});

beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
});

afterEach(() => {
    vi.restoreAllMocks();
});
