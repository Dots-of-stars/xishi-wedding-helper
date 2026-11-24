<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { RouterLink } from 'vue-router';
import { useSseStream } from '../composables/useSseStream';
import { useSmartScroll } from '../composables/useSmartScroll';

const quickPrompts = [
    '婚礼当天流程怎么安排？',
    '长辈席位怎么排更合适？',
    '推荐几个不尴尬的接亲游戏'
];

interface ChatMessage {
    id: number;
    type: 'bot' | 'user';
    text: string;
}

const leaving = ref(false);
const panelOpen = ref(false);
const messageInput = ref('');
const messages = ref<ChatMessage[]>([
    {
        id: 1,
        type: 'bot',
        text: '恭喜恭喜！我是迎宾小助手，婚礼流程、席位、喜糖和游戏都能问我呀。'
    }
]);
const chatMessages = ref<HTMLElement | null>(null);
const inputElement = ref<HTMLInputElement | null>(null);
let nextMessageId = 2;
const {
    streaming,
    start: startStream
} = useSseStream();
const {
    showJumpButton,
    handleScroll,
    scrollToLatest
} = useSmartScroll(chatMessages);

async function setChatOpen(open: boolean): Promise<void> {
    panelOpen.value = open;
    if (open) {
        await nextTick();
        window.setTimeout(() => inputElement.value?.focus(), 260);
    }
}

async function sendMessage(prompt?: string): Promise<void> {
    const message = (prompt || messageInput.value).trim();
    if (!message || streaming.value) {
        return;
    }

    messages.value.push({
        id: nextMessageId++,
        type: 'user',
        text: message
    });
    messageInput.value = '';
    const reply: ChatMessage = {
        id: nextMessageId++,
        type: 'bot',
        text: ''
    };
    messages.value.push(reply);
    await scrollToLatest();

    let hasReceivedText = false;

    try {
        await startStream({
            url: '/api/ai/public-chat',
            method: 'POST',
            body: { message },
            onRetry() {
                hasReceivedText = false;
                reply.text = '正在重新连接...';
            },
            onBatch(text) {
                hasReceivedText = true;
                reply.text += text;
                void scrollToLatest();
            }
        });
        if (!hasReceivedText) {
            reply.text = '我先去准备喜糖啦，请稍后再问呀。';
        }
    } catch (error) {
        reply.text = error instanceof Error
            ? error.message || '迎宾小助手暂时不在线'
            : '迎宾小助手暂时不在线';
    } finally {
        await scrollToLatest();
        inputElement.value?.focus();
    }
}

function handleKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
        void setChatOpen(false);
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
    <div class="welcome-grain" aria-hidden="true"></div>
    <div class="welcome-orbit welcome-orbit-one" aria-hidden="true"></div>
    <div class="welcome-orbit welcome-orbit-two" aria-hidden="true"></div>

    <main class="welcome-shell">
        <header class="welcome-header">
            <span class="welcome-seal">囍</span>
            <p class="welcome-eyebrow">XISHI WEDDING · SPRING JOY</p>
            <h1 class="welcome-title">囍事帮 <span>·</span> 迎春</h1>
            <div class="welcome-divider" aria-hidden="true">
                <span></span>
                <i></i>
                <span></span>
            </div>
        </header>

        <section class="welcome-center" aria-label="进入囍事帮">
            <div class="joy-halo" aria-hidden="true"></div>
            <RouterLink
                class="joy-gate"
                to="/select-role"
                aria-label="新春欢乐，进入角色选择"
                @click="leaving = true">
                <span class="joy-character">新</span>
                <span class="joy-character">春</span>
                <span class="joy-character">欢</span>
                <span class="joy-character">乐</span>
                <span class="joy-shine" aria-hidden="true"></span>
            </RouterLink>
            <p class="welcome-enter-hint">轻触开启 · 共赴良辰</p>
        </section>

        <footer class="welcome-footer">
            <span class="footer-line"></span>
            <p>一岁一礼 · 一寸欢喜</p>
            <span class="footer-line"></span>
        </footer>
    </main>

    <button
        class="welcome-ai-fab"
        :class="{ 'is-open': panelOpen }"
        type="button"
        :aria-label="panelOpen ? '关闭迎宾小助手' : '打开迎宾小助手'"
        aria-controls="welcome-chat-panel"
        :aria-expanded="panelOpen"
        @click="setChatOpen(!panelOpen)">
        <span class="welcome-fab-glow" aria-hidden="true"></span>
        <svg class="welcome-fab-svg" viewBox="0 0 76 78" role="img" aria-label="戴金冠的红色福袋助手">
            <defs>
                <linearGradient id="bagRed" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0%" stop-color="#ef4a45" />
                    <stop offset="55%" stop-color="#c91f29" />
                    <stop offset="100%" stop-color="#8b0711" />
                </linearGradient>
                <linearGradient id="bagGold" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="0%" stop-color="#fff2b6" />
                    <stop offset="100%" stop-color="#d29620" />
                </linearGradient>
            </defs>
            <path d="M24 18Q25 9 38 9q13 0 14 9" fill="#8e0712" stroke="#efc75d" stroke-width="2" />
            <path d="M22 24Q10 35 10 55q0 15 28 15t28-15Q66 35 54 24Z" fill="url(#bagRed)" stroke="#f0c75e" stroke-width="2" />
            <path d="m24 18 7 8-8 7-7-8Zm28 0-7 8 8 7 7-8Z" fill="url(#bagGold)" />
            <path d="M25 26q13 8 26 0" fill="none" stroke="#ffd76a" stroke-width="2" stroke-linecap="round" />
            <path d="m30 15 3-10 5 7 5-7 3 10Z" fill="url(#bagGold)" stroke="#9e6812" stroke-width="1" />
            <circle cx="28.5" cy="43" r="3.3" fill="#fff9df" />
            <circle cx="47.5" cy="43" r="3.3" fill="#fff9df" />
            <circle cx="29" cy="43" r="1.4" fill="#3b1111" />
            <circle cx="48" cy="43" r="1.4" fill="#3b1111" />
            <path d="M34 52q4 4 8 0" fill="none" stroke="#7d1015" stroke-width="2" stroke-linecap="round" />
            <ellipse cx="22" cy="49" rx="4" ry="2.3" fill="#f47e78" opacity="0.55" />
            <ellipse cx="54" cy="49" rx="4" ry="2.3" fill="#f47e78" opacity="0.55" />
            <path d="M38 56v7" stroke="#ffd76a" stroke-width="2" stroke-linecap="round" />
            <circle cx="38" cy="65" r="3" fill="#ffd76a" />
        </svg>
        <span class="welcome-fab-label">迎宾小助手</span>
    </button>

    <aside
        id="welcome-chat-panel"
        class="welcome-chat-panel"
        :class="{ 'is-open': panelOpen }"
        :aria-hidden="!panelOpen"
        aria-label="通用迎宾客服">
        <header class="welcome-chat-header">
            <div class="welcome-chat-avatar" aria-hidden="true">
                <svg viewBox="0 0 48 48">
                    <defs>
                        <linearGradient id="avatarRed" x1="0" y1="0" x2="1" y2="1">
                            <stop offset="0%" stop-color="#ee4b46" />
                            <stop offset="100%" stop-color="#9d1018" />
                        </linearGradient>
                    </defs>
                    <circle cx="24" cy="25" r="16" fill="url(#avatarRed)" stroke="#f0c960" stroke-width="1.7" />
                    <path d="m17 12 4-8 3 6 4-6 3 8Z" fill="#ffd76a" />
                    <circle cx="18.5" cy="24" r="2.8" fill="#fff8db" />
                    <circle cx="29.5" cy="24" r="2.8" fill="#fff8db" />
                    <path d="M19 32q5 4 10 0" fill="none" stroke="#711016" stroke-width="1.8" stroke-linecap="round" />
                </svg>
            </div>
            <div class="welcome-chat-title">
                <strong>囍事迎宾小助手</strong>
                <span>喜气在线 · 有问必答</span>
            </div>
            <button class="welcome-chat-close" type="button" aria-label="关闭迎宾客服" @click="setChatOpen(false)">×</button>
        </header>

        <div ref="chatMessages" class="welcome-chat-messages" aria-live="polite" @scroll.passive="handleScroll">
            <div
                v-for="message in messages"
                :key="message.id"
                class="welcome-chat-row"
                :class="message.type === 'user' ? 'user-row' : 'bot-row'">
                <div
                    class="welcome-chat-bubble"
                    :class="message.type === 'user' ? 'user-bubble' : 'bot-bubble'">
                    <span v-if="message.text">{{ message.text }}</span>
                    <span v-else class="welcome-typing-dots" aria-label="正在思考">
                        <i></i><i></i><i></i>
                    </span>
                </div>
            </div>
            <button
                v-if="showJumpButton"
                class="welcome-chat-jump"
                type="button"
                @click="scrollToLatest(true)">
                回到最新
            </button>
        </div>

        <div v-if="messages.length <= 2" class="welcome-quick-prompts">
            <button
                v-for="prompt in quickPrompts"
                :key="prompt"
                type="button"
                :disabled="streaming"
                @click="sendMessage(prompt)">
                {{ prompt }}
            </button>
        </div>

        <form class="welcome-chat-input-row" @submit.prevent="sendMessage()">
            <input
                ref="inputElement"
                v-model="messageInput"
                class="welcome-chat-input"
                type="text"
                maxlength="300"
                autocomplete="off"
                placeholder="问问婚礼上的事...">
            <button class="welcome-chat-send" type="submit" :disabled="streaming">
                {{ streaming ? '回复中' : '发送' }}
            </button>
        </form>
    </aside>
</template>

<style scoped>
.welcome-chat-messages {
    position: relative;
}

.welcome-chat-jump {
    position: sticky;
    bottom: 8px;
    left: 50%;
    display: block;
    width: max-content;
    margin: 8px auto 0;
    padding: 7px 12px;
    border: 1px solid rgba(255, 222, 130, 0.42);
    border-radius: 999px;
    color: #fff8df;
    background: rgba(109, 6, 11, 0.88);
    box-shadow: 0 8px 18px rgba(54, 5, 9, 0.22);
    cursor: pointer;
    backdrop-filter: blur(8px);
}

.welcome-quick-prompts {
    display: flex;
    gap: 7px;
    padding: 0 14px 10px;
    overflow-x: auto;
}

.welcome-quick-prompts button {
    flex: 0 0 auto;
    padding: 7px 10px;
    border: 1px solid rgba(255, 222, 130, 0.24);
    border-radius: 999px;
    color: #ffe7a4;
    background: rgba(255, 255, 255, 0.07);
    cursor: pointer;
}

.welcome-quick-prompts button:disabled {
    opacity: 0.5;
}
</style>
