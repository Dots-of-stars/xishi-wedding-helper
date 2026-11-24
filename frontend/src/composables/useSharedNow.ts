import { onBeforeUnmount, onMounted, readonly, ref } from 'vue';

const now = ref(Date.now());
let subscribers = 0;
let timer: number | null = null;

function startTimer(): void {
    if (timer !== null) {
        return;
    }
    timer = window.setInterval(() => {
        now.value = Date.now();
    }, 1000);
}

function stopTimerIfUnused(): void {
    if (subscribers > 0 || timer === null) {
        return;
    }
    window.clearInterval(timer);
    timer = null;
}

export function useSharedNow() {
    onMounted(() => {
        subscribers += 1;
        now.value = Date.now();
        startTimer();
    });

    onBeforeUnmount(() => {
        subscribers = Math.max(0, subscribers - 1);
        stopTimerIfUnused();
    });

    return readonly(now);
}
