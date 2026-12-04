export interface PacedTextOptions {
    onUpdate: (text: string) => void;
    baseDelayMs?: number;
    commaDelayMs?: number;
    sentenceDelayMs?: number;
    lineDelayMs?: number;
}

export interface PacedText {
    push(text: string): void;
    finish(): Promise<void>;
    flush(): string;
    reset(): void;
}

const COMMA_BREAK = /[，、；：,;:]/;
const SENTENCE_BREAK = /[。！？!?]/;

export function createPacedText(options: PacedTextOptions): PacedText {
    const baseDelayMs = options.baseDelayMs ?? 26;
    const commaDelayMs = options.commaDelayMs ?? 72;
    const sentenceDelayMs = options.sentenceDelayMs ?? 145;
    const lineDelayMs = options.lineDelayMs ?? 180;

    let queue: string[] = [];
    let rendered = '';
    let timer: number | null = null;
    let resolveDrain: (() => void) | null = null;

    function resolveWhenDrained(): void {
        if (queue.length === 0 && timer === null && resolveDrain) {
            const resolve = resolveDrain;
            resolveDrain = null;
            resolve();
        }
    }

    function delayFor(character: string): number {
        if (character === '\n') {
            return lineDelayMs;
        }
        if (SENTENCE_BREAK.test(character)) {
            return sentenceDelayMs;
        }
        if (COMMA_BREAK.test(character)) {
            return commaDelayMs;
        }
        return baseDelayMs;
    }

    function tick(): void {
        timer = null;
        if (queue.length === 0) {
            resolveWhenDrained();
            return;
        }

        const nextText = queue.shift() || '';
        rendered += nextText;
        options.onUpdate(rendered);

        if (queue.length > 0) {
            timer = window.setTimeout(tick, delayFor(nextText));
        } else {
            resolveWhenDrained();
        }
    }

    function schedule(): void {
        if (timer === null && queue.length > 0) {
            timer = window.setTimeout(tick, 0);
        }
    }

    function push(text: string): void {
        if (!text) {
            return;
        }
        queue.push(...Array.from(text));
        schedule();
    }

    function finish(): Promise<void> {
        if (queue.length === 0 && timer === null) {
            return Promise.resolve();
        }
        return new Promise((resolve) => {
            resolveDrain = resolve;
            schedule();
        });
    }

    function flush(): string {
        if (timer !== null) {
            window.clearTimeout(timer);
            timer = null;
        }
        if (queue.length > 0) {
            rendered += queue.join('');
            queue = [];
            options.onUpdate(rendered);
        }
        resolveWhenDrained();
        return rendered;
    }

    function reset(): void {
        if (timer !== null) {
            window.clearTimeout(timer);
            timer = null;
        }
        queue = [];
        rendered = '';
        resolveWhenDrained();
    }

    return {
        push,
        finish,
        flush,
        reset
    };
}
