import { onBeforeUnmount, ref } from 'vue';

interface SpeechResultAlternative {
    transcript: string;
}

interface SpeechResultList {
    length: number;
    [index: number]: SpeechResultAlternative;
}

interface SpeechResultCollection {
    length: number;
    [index: number]: SpeechResultList;
}

interface SpeechRecognitionEventLike {
    results: SpeechResultCollection;
}

interface SpeechRecognitionLike {
    lang: string;
    interimResults: boolean;
    continuous: boolean;
    onresult: ((event: SpeechRecognitionEventLike) => void) | null;
    onerror: (() => void) | null;
    onend: (() => void) | null;
    start(): void;
    stop(): void;
}

type SpeechRecognitionConstructor = new () => SpeechRecognitionLike;

interface SpeechWindow {
    SpeechRecognition?: SpeechRecognitionConstructor;
    webkitSpeechRecognition?: SpeechRecognitionConstructor;
}

export function useVoiceInput() {
    const speechWindow = window as unknown as SpeechWindow;
    const Recognition = speechWindow.SpeechRecognition || speechWindow.webkitSpeechRecognition;
    const supported = Boolean(Recognition);
    const listening = ref(false);
    const error = ref('');
    let recognition: SpeechRecognitionLike | null = null;

    function start(onResult: (text: string) => void): boolean {
        if (!Recognition) {
            error.value = '当前浏览器不支持语音输入，请直接键入任务';
            return false;
        }
        recognition?.stop();
        error.value = '';
        listening.value = true;
        recognition = new Recognition();
        recognition.lang = 'zh-CN';
        recognition.interimResults = false;
        recognition.continuous = false;
        recognition.onresult = (event) => {
            const alternatives = event.results[0];
            if (alternatives?.[0]?.transcript) {
                onResult(alternatives[0].transcript.trim());
            }
        };
        recognition.onerror = () => {
            error.value = '语音识别失败，请检查麦克风权限';
        };
        recognition.onend = () => {
            listening.value = false;
        };
        try {
            recognition.start();
            return true;
        } catch {
            listening.value = false;
            error.value = '无法启动语音识别';
            return false;
        }
    }

    function stop(): void {
        recognition?.stop();
        recognition = null;
        listening.value = false;
    }

    onBeforeUnmount(stop);

    return {
        supported,
        listening,
        error,
        start,
        stop
    };
}
