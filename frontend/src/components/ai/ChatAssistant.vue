<script setup lang="ts">
import {
    computed,
    nextTick,
    onBeforeUnmount,
    onMounted,
    reactive,
    ref
} from 'vue';
import { useSseStream } from '../../composables/useSseStream';
import { useSmartScroll } from '../../composables/useSmartScroll';
import { createPacedText } from '../../utils/pacedText';

interface AssistantMessage {
    id: number;
    type: 'user' | 'assistant';
    text: string;
    typing?: boolean;
}

const quickPrompts = [
    '帮我梳理今天要做的任务',
    '怎么安排婚礼当天的流程？',
    '给我一个接亲游戏建议'
];

const open = ref(false);
const input = ref('');
const writing = ref(false);
const inputElement = ref<HTMLInputElement | null>(null);
const messageList = ref<HTMLElement | null>(null);
const messages = ref<AssistantMessage[]>([
    {
        id: 1,
        type: 'assistant',
        text: '我是囍事帮智能助手，可以帮你查询任务、推进状态，也能回答婚礼筹备问题。'
    }
]);
let nextId = 2;

const { streaming, start } = useSseStream();
let activeReply: AssistantMessage | null = null;
const pacedText = createPacedText({
    onUpdate(text) {
        if (activeReply) {
            activeReply.text = text;
        }
        void scrollToLatest();
    }
});
const busy = computed(() => streaming.value || writing.value);
const {
    showJumpButton,
    handleScroll,
    scrollToLatest
} = useSmartScroll(messageList);

async function toggleOpen(): Promise<void> {
    if (open.value) {
        open.value = false;
        return;
    }
    await openAssistant();
}

async function openAssistant(): Promise<void> {
    open.value = true;
    await nextTick();
    window.setTimeout(() => inputElement.value?.focus(), 220);
    await scrollToLatest(true);
}

async function send(prompt?: string): Promise<void> {
    const message = (prompt || input.value).trim();
    if (!message || busy.value) {
        return;
    }
    messages.value.push({
        id: nextId++,
        type: 'user',
        text: message
    });
    input.value = '';
    const reply = reactive<AssistantMessage>({
        id: nextId++,
        type: 'assistant',
        text: '',
        typing: true
    });
    messages.value.push(reply);
    activeReply = reply;
    writing.value = true;
    await scrollToLatest();

    let received = false;
    try {
        await start({
            url: `/api/ai/agent/stream?message=${encodeURIComponent(message)}`,
            method: 'GET',
            onRetry() {
                received = false;
                pacedText.reset();
                reply.text = '连接中断，正在重新连接...';
                reply.typing = false;
            },
            onBatch(text) {
                received = true;
                reply.typing = true;
                pacedText.push(text);
                void scrollToLatest();
            }
        });
        await pacedText.finish();
        if (!received) {
            reply.text = '助手暂时没有返回内容，请稍后再试。';
        }
    } catch (error) {
        const partial = pacedText.flush();
        const message = error instanceof Error
            ? error.message || '智能助手连接失败'
            : '智能助手连接失败';
        reply.text = partial ? `${partial}\n\n${message}` : message;
    } finally {
        reply.typing = false;
        activeReply = null;
        writing.value = false;
        await scrollToLatest();
        inputElement.value?.focus();
    }
}

function handleKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape' && open.value) {
        open.value = false;
    }
}

onMounted(() => {
    document.addEventListener('keydown', handleKeydown);
});

onBeforeUnmount(() => {
    pacedText.reset();
    document.removeEventListener('keydown', handleKeydown);
});

defineExpose({
    openAssistant
});
</script>

<template>
    <button
        class="assistant-fab"
        :class="{ 'is-open': open }"
        type="button"
        :aria-expanded="open"
        aria-controls="assistant-drawer"
        :aria-label="open ? '关闭智能助手' : '打开智能助手'"
        @click="toggleOpen">
        <span class="assistant-pulse" aria-hidden="true"></span>
        <svg viewBox="0 0 56 56" aria-hidden="true">
            <defs>
                <linearGradient id="assistantHead" x1="0" y1="0" x2="1" y2="1">
                    <stop class="assistant-head-start" offset="0%" />
                    <stop class="assistant-head-end" offset="100%" />
                </linearGradient>
                <linearGradient id="assistantGold" x1="0" y1="0" x2="0" y2="1">
                    <stop class="assistant-gold-start" offset="0%" />
                    <stop class="assistant-gold-end" offset="100%" />
                </linearGradient>
            </defs>
            <path d="m18 15 4-10 6 7 6-7 4 10Z" fill="url(#assistantGold)" />
            <rect class="assistant-face" x="10" y="15" width="36" height="32" rx="15" fill="url(#assistantHead)" stroke-width="2" />
            <circle class="assistant-eye" cx="21" cy="29" r="4" />
            <circle class="assistant-eye" cx="35" cy="29" r="4" />
            <circle class="assistant-pupil" cx="21" cy="29" r="1.6" />
            <circle class="assistant-pupil" cx="35" cy="29" r="1.6" />
            <path class="assistant-smile" d="M23 38q5 4 10 0" fill="none" stroke-width="2.2" stroke-linecap="round" />
            <path class="assistant-smile" d="M28 47v5" stroke-width="2" stroke-linecap="round" />
            <circle class="assistant-smile-fill" cx="28" cy="53" r="3" />
        </svg>
    </button>

    <Transition name="assistant-drawer">
        <aside
            v-if="open"
            id="assistant-drawer"
            class="assistant-drawer"
            aria-label="囍事帮智能助手">
            <header>
                <span class="assistant-avatar">
                    <svg viewBox="0 0 28 28" aria-hidden="true">
                        <circle class="assistant-avatar-face" cx="14" cy="15" r="10" />
                        <circle class="assistant-avatar-eye" cx="10.5" cy="14" r="2" />
                        <circle class="assistant-avatar-eye" cx="17.5" cy="14" r="2" />
                        <path class="assistant-avatar-smile" d="M11 19q3 2 6 0" fill="none" stroke-linecap="round" />
                    </svg>
                </span>
                <div>
                    <strong>囍事帮智能助手</strong>
                    <small>{{ streaming ? '正在认真思考' : writing ? '正在轻声作答' : '在线 · 随时听候' }}</small>
                </div>
                <button type="button" aria-label="关闭" @click="open = false">×</button>
            </header>

            <div ref="messageList" class="assistant-messages" @scroll.passive="handleScroll">
                <article
                    v-for="message in messages"
                    :key="message.id"
                    :class="message.type">
                    <p v-if="message.text">
                        {{ message.text }}<span v-if="message.typing" class="assistant-caret" aria-hidden="true"></span>
                    </p>
                    <span v-else class="assistant-dots" aria-label="正在思考">
                        <i></i><i></i><i></i>
                    </span>
                </article>
                <button
                    v-if="showJumpButton"
                    class="assistant-jump"
                    type="button"
                    @click="scrollToLatest(true)">
                    回到最新
                </button>
            </div>

            <div v-if="messages.length <= 1" class="assistant-quick-prompts">
                <button
                    v-for="prompt in quickPrompts"
                    :key="prompt"
                    type="button"
                    :disabled="busy"
                    @click="send(prompt)">
                    {{ prompt }}
                </button>
            </div>

            <form @submit.prevent="send()">
                <input
                    ref="inputElement"
                    v-model="input"
                    type="text"
                    maxlength="300"
                    placeholder="问任务、流程，或让小助手帮忙..."
                    autocomplete="off">
                <button type="submit" :disabled="busy">
                    {{ busy ? '回复中' : '发送' }}
                </button>
            </form>
        </aside>
    </Transition>
</template>

<style scoped>
.assistant-fab {
    position: fixed;
    right: 24px;
    bottom: 24px;
    z-index: 80;
    width: 68px;
    height: 68px;
    display: grid;
    place-items: center;
    padding: 0;
    border: 1px solid color-mix(in srgb, var(--app-primary, #d6a84b) 58%, white);
    border-radius: 50%;
    background: color-mix(in srgb, var(--app-primary, #8e0000) 92%, transparent);
    box-shadow:
        0 0 0 7px color-mix(in srgb, var(--app-primary, #b71c1c) 9%, transparent),
        0 18px 38px color-mix(in srgb, var(--app-primary-ink, #8e0000) 30%, transparent);
    cursor: pointer;
    animation: assistant-breathe 2.4s ease-in-out infinite;
    transition: transform 180ms cubic-bezier(0.2, 1.5, 0.4, 1);
}

.assistant-fab:hover,
.assistant-fab:active {
    transform: scale(1.08);
}

.assistant-fab.is-open {
    transform: scale(0.92);
}

.assistant-fab svg {
    width: 49px;
    height: 49px;
}

.assistant-head-start {
    stop-color: color-mix(in srgb, var(--app-primary, #ef4844) 72%, white);
}

.assistant-head-end {
    stop-color: var(--app-primary-ink, #930811);
}

.assistant-gold-start {
    stop-color: color-mix(in srgb, var(--app-primary-soft, #fff2b7) 78%, white);
}

.assistant-gold-end {
    stop-color: var(--app-primary, #d4a43b);
}

.assistant-face {
    stroke: var(--app-primary-soft, #f0ca6c);
}

.assistant-eye {
    fill: var(--app-hero-text, #fff8dc);
}

.assistant-pupil {
    fill: var(--app-primary-ink, #4a0c0e);
}

.assistant-smile {
    stroke: var(--app-primary-soft, #f6d675);
}

.assistant-smile-fill {
    fill: var(--app-primary-soft, #f2ce75);
}

.assistant-pulse {
    position: absolute;
    inset: -8px;
    border: 1px solid color-mix(in srgb, var(--app-primary, #d6a84b) 42%, transparent);
    border-radius: inherit;
    animation: assistant-ring 2s ease-out infinite;
}

.assistant-drawer {
    position: fixed;
    right: 24px;
    bottom: 104px;
    z-index: 79;
    width: min(410px, calc(100vw - 28px));
    height: min(620px, calc(100vh - 140px));
    display: grid;
    grid-template-rows: auto minmax(0, 1fr) auto;
    overflow: hidden;
    border: 1px solid color-mix(in srgb, var(--app-primary, #d6a84b) 36%, transparent);
    border-radius: 26px;
    color: var(--app-text, #fff8df);
    background:
        radial-gradient(circle at 90% 0, color-mix(in srgb, var(--app-primary, #b71c1c) 16%, transparent), transparent 14rem),
        color-mix(in srgb, var(--app-surface, #fffaf5) 94%, transparent);
    box-shadow: 0 30px 70px var(--app-shadow-strong, rgba(47, 4, 8, 0.34));
    backdrop-filter: blur(18px);
}

.assistant-drawer > header {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 16px 17px;
    border-bottom: 1px solid var(--app-line, rgba(255, 222, 130, 0.14));
}

.assistant-avatar {
    width: 40px;
    height: 40px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 13px;
    background: var(--app-primary-soft, rgba(255, 255, 255, 0.08));
}

.assistant-avatar svg {
    width: 32px;
    height: 32px;
}

.assistant-avatar-face {
    fill: var(--app-primary, #c62828);
    stroke: var(--app-primary-soft, #f0ca6c);
}

.assistant-avatar-eye {
    fill: var(--app-hero-text, #fff5cc);
}

.assistant-avatar-smile {
    stroke: var(--app-hero-text, #ffe69b);
    stroke-width: 1.3;
}

.assistant-drawer header div {
    flex: 1;
}

.assistant-drawer header strong,
.assistant-drawer header small {
    display: block;
}

.assistant-drawer header small {
    margin-top: 3px;
    color: var(--app-muted, rgba(255, 248, 223, 0.6));
    font-size: 12px;
    line-height: 1.55;
}

.assistant-drawer header button {
    width: 38px;
    height: 38px;
    border: 1px solid var(--app-line, rgba(255, 222, 130, 0.2));
    border-radius: 50%;
    color: var(--app-primary, #ffe49a);
    background: var(--app-surface-2, rgba(255, 255, 255, 0.06));
    cursor: pointer;
}

.assistant-messages {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 15px;
    padding: 19px 17px;
    overflow-y: auto;
    scrollbar-color: color-mix(in srgb, var(--app-primary) 30%, transparent) transparent;
}

.assistant-messages article {
    max-width: 88%;
    padding: 13px 16px;
    border-radius: 18px;
    font-size: 14px;
    line-height: 1.95;
}

.assistant-messages article p {
    margin: 0;
    white-space: pre-wrap;
}

.assistant-messages article.assistant {
    align-self: flex-start;
    border-bottom-left-radius: 5px;
    color: var(--app-text, #fff1c2);
    background: var(--app-surface-2, rgba(255, 255, 255, 0.09));
}

.assistant-messages article.user {
    align-self: flex-end;
    border-bottom-right-radius: 5px;
    color: var(--app-hero-text, #5e0a0f);
    background: var(--app-primary, #f2d17e);
}

.assistant-dots {
    display: inline-flex;
    gap: 5px;
    padding: 4px 2px;
}

.assistant-dots i {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--app-primary, #ffb54b);
    animation: assistant-dot 1s ease-in-out infinite;
}

.assistant-dots i:nth-child(2) {
    animation-delay: 0.14s;
}

.assistant-dots i:nth-child(3) {
    animation-delay: 0.28s;
}

.assistant-caret {
    display: inline-block;
    width: 2px;
    height: 1.05em;
    margin-left: 2px;
    border-radius: 2px;
    background: var(--app-primary);
    vertical-align: -0.14em;
    animation: assistant-caret 0.8s steps(2, end) infinite;
}

.assistant-jump {
    position: sticky;
    bottom: 0;
    align-self: center;
    padding: 6px 12px;
    border: 1px solid var(--app-line-strong, rgba(255, 222, 130, 0.32));
    border-radius: 999px;
    color: var(--app-primary-ink, #ffe7a1);
    background: var(--app-surface, rgba(75, 4, 9, 0.92));
    cursor: pointer;
}

.assistant-drawer form {

    align-items: center;
    display: flex;
    gap: 9px;
    padding: 14px;
    border-top: 1px solid var(--app-line, rgba(255, 222, 130, 0.14));
}

.assistant-quick-prompts {
    display: flex;
    gap: 7px;
    padding: 0 14px 10px;
    overflow-x: auto;
}

.assistant-quick-prompts button {
    flex: 0 0 auto;
    padding: 7px 10px;
    border: 1px solid var(--app-line-strong, rgba(255, 222, 130, 0.18));
    border-radius: 999px;
    color: var(--app-primary-ink, #ffe6a0);
    background: var(--app-primary-soft, rgba(255, 255, 255, 0.06));
    cursor: pointer;
}

.assistant-quick-prompts button:disabled {
    opacity: 0.5;
}

.assistant-drawer input {
    min-width: 0;
    flex: 1;
    min-height: 44px;
    padding: 0 13px;
    border: 1px solid var(--app-line-strong, rgba(255, 222, 130, 0.2));
    border-radius: 13px;
    color: var(--app-text, #fff8df);
    background: var(--app-surface-2, rgba(255, 255, 255, 0.08));
    outline: none;
}

.assistant-drawer input::placeholder {
    color: var(--app-muted, rgba(255, 248, 223, 0.42));
}

.assistant-drawer form button {
    min-width: 68px;
    border: 0;
    border-radius: 13px;
    color: var(--app-hero-text, #6f0a10);
    background: var(--app-primary, #f2d17e);
    font-weight: 800;
    cursor: pointer;
}

.assistant-drawer form button:disabled {
    opacity: 0.6;
}

.assistant-drawer-enter-active,
.assistant-drawer-leave-active {
    transition:
        opacity 180ms ease,
        transform 220ms cubic-bezier(0.2, 0.9, 0.25, 1);
    transform-origin: right bottom;
}

.assistant-drawer-enter-from,
.assistant-drawer-leave-to {
    opacity: 0;
    transform: translateY(18px) scale(0.96);
}

@keyframes assistant-breathe {
    50% {
        box-shadow:
            0 0 0 10px color-mix(in srgb, var(--app-primary) 7%, transparent),
            0 20px 44px color-mix(in srgb, var(--app-primary-ink) 34%, transparent);
    }
}

@keyframes assistant-ring {
    to {
        opacity: 0;
        transform: scale(1.28);
    }
}

@keyframes assistant-dot {
    50% {
        opacity: 0.35;
        transform: translateY(-3px);
    }
}

@keyframes assistant-caret {
    50% {
        opacity: 0.15;
    }
}

body.elder-mode .assistant-drawer {
    width: min(470px, calc(100vw - 24px));
}

@media (max-width: 620px) {
    .assistant-fab {
        display: none;
    }

    .assistant-drawer {
        right: 10px;
        bottom: calc(max(10px, env(safe-area-inset-bottom)) + 82px);
        left: 10px;
        width: auto;
        height: min(72dvh, 640px);
        border-radius: 24px;
    }
}

@media (prefers-reduced-motion: reduce) {
    .assistant-fab,
    .assistant-pulse,
    .assistant-dots i,
    .assistant-caret {
        animation: none;
    }
}
</style>
