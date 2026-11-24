<script setup lang="ts">
import {
    nextTick,
    onBeforeUnmount,
    onMounted,
    ref
} from 'vue';
import { useSseStream } from '../../composables/useSseStream';
import { useSmartScroll } from '../../composables/useSmartScroll';

interface AssistantMessage {
    id: number;
    type: 'user' | 'assistant';
    text: string;
}

const quickPrompts = [
    '帮我梳理今天要做的任务',
    '怎么安排婚礼当天的流程？',
    '给我一个接亲游戏建议'
];

const open = ref(false);
const input = ref('');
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
const {
    showJumpButton,
    handleScroll,
    scrollToLatest
} = useSmartScroll(messageList);

async function toggleOpen(): Promise<void> {
    open.value = !open.value;
    if (open.value) {
        await nextTick();
        window.setTimeout(() => inputElement.value?.focus(), 220);
        await scrollToLatest(true);
    }
}

async function send(prompt?: string): Promise<void> {
    const message = (prompt || input.value).trim();
    if (!message || streaming.value) {
        return;
    }
    messages.value.push({
        id: nextId++,
        type: 'user',
        text: message
    });
    input.value = '';
    const reply: AssistantMessage = {
        id: nextId++,
        type: 'assistant',
        text: ''
    };
    messages.value.push(reply);
    await scrollToLatest();

    let received = false;
    try {
        await start({
            url: `/api/ai/agent/stream?message=${encodeURIComponent(message)}`,
            method: 'GET',
            onRetry() {
                received = false;
                reply.text = '连接中断，正在重新连接...';
            },
            onBatch(text) {
                received = true;
                reply.text += text;
                void scrollToLatest();
            }
        });
        if (!received) {
            reply.text = '助手暂时没有返回内容，请稍后再试。';
        }
    } catch (error) {
        reply.text = error instanceof Error
            ? error.message || '智能助手连接失败'
            : '智能助手连接失败';
    } finally {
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
    document.removeEventListener('keydown', handleKeydown);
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
                    <stop offset="0%" stop-color="#ef4844" />
                    <stop offset="100%" stop-color="#930811" />
                </linearGradient>
                <linearGradient id="assistantGold" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stop-color="#fff2b7" />
                    <stop offset="100%" stop-color="#d4a43b" />
                </linearGradient>
            </defs>
            <path d="m18 15 4-10 6 7 6-7 4 10Z" fill="url(#assistantGold)" />
            <rect x="10" y="15" width="36" height="32" rx="15" fill="url(#assistantHead)" stroke="#f0ca6c" stroke-width="2" />
            <circle cx="21" cy="29" r="4" fill="#fff8dc" />
            <circle cx="35" cy="29" r="4" fill="#fff8dc" />
            <circle cx="21" cy="29" r="1.6" fill="#4a0c0e" />
            <circle cx="35" cy="29" r="1.6" fill="#4a0c0e" />
            <path d="M23 38q5 4 10 0" fill="none" stroke="#f6d675" stroke-width="2.2" stroke-linecap="round" />
            <path d="M28 47v5" stroke="#f2ce75" stroke-width="2" stroke-linecap="round" />
            <circle cx="28" cy="53" r="3" fill="#f2ce75" />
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
                        <circle cx="14" cy="15" r="10" fill="#c62828" stroke="#f0ca6c" />
                        <circle cx="10.5" cy="14" r="2" fill="#fff5cc" />
                        <circle cx="17.5" cy="14" r="2" fill="#fff5cc" />
                        <path d="M11 19q3 2 6 0" fill="none" stroke="#ffe69b" stroke-linecap="round" />
                    </svg>
                </span>
                <div>
                    <strong>囍事帮智能助手</strong>
                    <small>{{ streaming ? '正在认真思考' : '在线 · 随时听候' }}</small>
                </div>
                <button type="button" aria-label="关闭" @click="open = false">×</button>
            </header>

            <div ref="messageList" class="assistant-messages" @scroll.passive="handleScroll">
                <article
                    v-for="message in messages"
                    :key="message.id"
                    :class="message.type">
                    <p v-if="message.text">{{ message.text }}</p>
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
                    :disabled="streaming"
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
                <button type="submit" :disabled="streaming">
                    {{ streaming ? '回复中' : '发送' }}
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
    border: 1px solid rgba(255, 224, 130, 0.55);
    border-radius: 50%;
    background: rgba(116, 7, 13, 0.92);
    box-shadow:
        0 0 0 7px rgba(255, 214, 100, 0.08),
        0 18px 38px rgba(80, 5, 10, 0.32);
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

.assistant-pulse {
    position: absolute;
    inset: -8px;
    border: 1px solid rgba(255, 215, 100, 0.38);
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
    border: 1px solid rgba(255, 218, 113, 0.4);
    border-radius: 26px;
    color: #fff8df;
    background:
        linear-gradient(160deg, rgba(116, 8, 14, 0.96), rgba(58, 3, 8, 0.97));
    box-shadow: 0 30px 70px rgba(47, 4, 8, 0.42);
    backdrop-filter: blur(18px);
}

.assistant-drawer > header {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 16px 17px;
    border-bottom: 1px solid rgba(255, 222, 130, 0.14);
}

.assistant-avatar {
    width: 40px;
    height: 40px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 13px;
    background: rgba(255, 255, 255, 0.08);
}

.assistant-avatar svg {
    width: 32px;
    height: 32px;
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
    color: rgba(255, 248, 223, 0.6);
}

.assistant-drawer header button {
    width: 38px;
    height: 38px;
    border: 1px solid rgba(255, 222, 130, 0.2);
    border-radius: 50%;
    color: #ffe49a;
    background: rgba(255, 255, 255, 0.06);
    cursor: pointer;
}

.assistant-messages {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 17px;
    overflow-y: auto;
    scrollbar-color: rgba(255, 222, 130, 0.25) transparent;
}

.assistant-messages article {
    max-width: 86%;
    padding: 11px 14px;
    border-radius: 17px;
    line-height: 1.7;
}

.assistant-messages article p {
    margin: 0;
    white-space: pre-wrap;
}

.assistant-messages article.assistant {
    align-self: flex-start;
    border-bottom-left-radius: 5px;
    color: #fff1c2;
    background: rgba(255, 255, 255, 0.09);
}

.assistant-messages article.user {
    align-self: flex-end;
    border-bottom-right-radius: 5px;
    color: #5e0a0f;
    background: #f2d17e;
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
    background: #ffb54b;
    animation: assistant-dot 1s ease-in-out infinite;
}

.assistant-dots i:nth-child(2) {
    animation-delay: 0.14s;
}

.assistant-dots i:nth-child(3) {
    animation-delay: 0.28s;
}

.assistant-jump {
    position: sticky;
    bottom: 0;
    align-self: center;
    padding: 6px 12px;
    border: 1px solid rgba(255, 222, 130, 0.32);
    border-radius: 999px;
    color: #ffe7a1;
    background: rgba(75, 4, 9, 0.92);
    cursor: pointer;
}

.assistant-drawer form {
    display: flex;
    gap: 9px;
    padding: 14px;
    border-top: 1px solid rgba(255, 222, 130, 0.14);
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
    border: 1px solid rgba(255, 222, 130, 0.18);
    border-radius: 999px;
    color: #ffe6a0;
    background: rgba(255, 255, 255, 0.06);
    cursor: pointer;
}

.assistant-quick-prompts button:disabled {
    opacity: 0.5;
}

.assistant-drawer input {
    min-width: 0;
    flex: 1;
    padding: 0 13px;
    border: 1px solid rgba(255, 222, 130, 0.2);
    border-radius: 13px;
    color: #fff8df;
    background: rgba(255, 255, 255, 0.08);
    outline: none;
}

.assistant-drawer input::placeholder {
    color: rgba(255, 248, 223, 0.42);
}

.assistant-drawer form button {
    min-width: 68px;
    border: 0;
    border-radius: 13px;
    color: #6f0a10;
    background: #f2d17e;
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
            0 0 0 10px rgba(255, 214, 100, 0.05),
            0 20px 44px rgba(80, 5, 10, 0.38);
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

body.elder-mode .assistant-drawer {
    width: min(470px, calc(100vw - 24px));
}

@media (max-width: 620px) {
    .assistant-fab {
        right: 16px;
        bottom: 16px;
    }

    .assistant-drawer {
        right: 14px;
        bottom: 94px;
        width: calc(100vw - 28px);
        height: min(70vh, 620px);
    }
}

@media (prefers-reduced-motion: reduce) {
    .assistant-fab,
    .assistant-pulse,
    .assistant-dots i {
        animation: none;
    }
}
</style>
