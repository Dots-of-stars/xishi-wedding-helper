<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { RouterLink } from 'vue-router';
import { useSseStream } from '../composables/useSseStream';
import { useSmartScroll } from '../composables/useSmartScroll';
import { getCoupleInfo } from '../api/auth';

interface ChatMessage {
    id: number;
    type: 'bot' | 'user';
    text: string;
}

const quickPrompts = [
    '婚礼当天流程怎么安排？',
    '长辈席位怎么排更合适？',
    '推荐几个不尴尬的接亲游戏'
];

const panelOpen = ref(false);
const coupleLabel = ref('陈先生 & 李小姐');
const messageInput = ref('');
const messages = ref<ChatMessage[]>([
    {
        id: 1,
        type: 'bot',
        text: '你好呀，我是喜喜。婚礼流程、席位、礼金和接亲游戏，都可以先问我。'
    }
]);
const chatMessages = ref<HTMLElement | null>(null);
const inputElement = ref<HTMLInputElement | null>(null);
let nextMessageId = 2;

const weddingDate = new Date('2027-04-18T00:00:00+08:00');
const daysRemaining = computed(() => (
    Math.max(0, Math.ceil((weddingDate.getTime() - Date.now()) / 86_400_000))
));

const { streaming, start: startStream } = useSseStream();
const {
    showJumpButton,
    handleScroll,
    scrollToLatest
} = useSmartScroll(chatMessages);

async function setChatOpen(open: boolean): Promise<void> {
    panelOpen.value = open;
    if (open) {
        await nextTick();
        window.setTimeout(() => inputElement.value?.focus(), 240);
        await scrollToLatest(true);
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
            ? error.message || '迎宾助手暂时不在线'
            : '迎宾助手暂时不在线';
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

onMounted(async () => {
    document.addEventListener('keydown', handleKeydown);
    try {
        const couple = await getCoupleInfo();
        coupleLabel.value = [
            couple.groomName || '新郎',
            couple.brideName || '新娘'
        ].join(' & ');
    } catch {
        // 公开新人信息不可用时继续显示默认文案。
    }
});

onBeforeUnmount(() => {
    document.removeEventListener('keydown', handleKeydown);
});
</script>

<template>
    <main class="welcome-page">
        <div class="welcome-glow welcome-glow-a" aria-hidden="true"></div>
        <div class="welcome-glow welcome-glow-b" aria-hidden="true"></div>

        <div class="welcome-stage">
        <section class="welcome-phone">
            <header class="welcome-brand">
                <span class="welcome-seal">囍</span>
                <strong>囍事帮 · XI SHI</strong>
                <span class="welcome-online">在线</span>
            </header>

            <section class="welcome-hero">
                <div class="welcome-hero-orbit" aria-hidden="true"></div>
                <svg class="welcome-rings" viewBox="0 0 180 120" aria-hidden="true">
                    <circle cx="70" cy="60" r="36" />
                    <circle cx="112" cy="60" r="36" />
                    <path d="M101 29 112 17l11 12-11 11Z" />
                    <path d="m83 22 8-13 8 13" />
                </svg>
                <p class="welcome-eyebrow">WEDDING DAY · 2027</p>
                <h1 class="welcome-title">让爱，从容<br>抵达婚礼</h1>
                <p class="welcome-subtitle">从心动到圆满，AI 陪你走好每一步</p>
                <div class="welcome-couple">
                    <span>{{ coupleLabel }}</span>
                    <b>{{ daysRemaining }} 天后见</b>
                </div>
            </section>

            <section class="welcome-features" aria-label="囍事帮功能">
                <article>
                    <span class="feature-icon">
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M12 2.5c1 4.8 3.5 7.3 8.2 8.3-4.7 1-7.2 3.5-8.2 8.2-1-4.7-3.5-7.2-8.2-8.2C8.5 9.8 11 7.3 12 2.5Z" />
                        </svg>
                    </span>
                    <strong>AI 规划</strong>
                    <small>专属顾问</small>
                </article>
                <article>
                    <span class="feature-icon">
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M4 9h16v11H4zM2.5 6.5h19V10h-19zM12 6.5V20M7 3.5c2.5 0 5 3 5 3s-4.5.5-5-1c-.3-.9 0-2 0-2ZM17 3.5c-2.5 0-5 3-5 3s4.5.5 5-1c.3-.9 0-2 0-2Z" />
                        </svg>
                    </span>
                    <strong>礼金簿</strong>
                    <small>清晰记账</small>
                </article>
                <article>
                    <span class="feature-icon">
                        <svg viewBox="0 0 24 24" aria-hidden="true">
                            <path d="M5 4h14v16H5zM8 8h8M8 12h8M8 16h5" />
                        </svg>
                    </span>
                    <strong>筹备清单</strong>
                    <small>事事有数</small>
                </article>
            </section>

            <section class="welcome-countdown">
                <div>
                    <span>距离婚礼还有</span>
                    <strong>{{ daysRemaining }}<small>天</small></strong>
                    <p>愿所有期待，终成圆满</p>
                </div>
                <span class="countdown-orbit" aria-hidden="true"></span>
            </section>

            <RouterLink class="joy-gate" to="/select-role">
                开启我的婚礼筹备
                <span aria-hidden="true">→</span>
            </RouterLink>
            <p class="welcome-login-hint">已有身份？进入后选择对应账号登录</p>
        </section>

        <button
            class="welcome-ai-fab"
            type="button"
            :aria-expanded="panelOpen"
            aria-controls="welcome-chat-panel"
            aria-label="打开迎宾小助手"
            @click="setChatOpen(!panelOpen)">
            <span class="welcome-fab-glow" aria-hidden="true"></span>
            <svg viewBox="0 0 32 32" aria-hidden="true">
                <path d="M16 3c1.2 6 4.3 9.1 10 10-5.7 1.2-8.8 4.3-10 10-1.2-5.7-4.3-8.8-10-10 5.7-.9 8.8-4 10-10Z" />
            </svg>
            <span class="welcome-fab-label">问我</span>
        </button>

        <Transition name="welcome-chat">
            <aside
                v-if="panelOpen"
                id="welcome-chat-panel"
                class="welcome-chat-panel vue-welcome-chat-panel"
                aria-label="迎宾小助手">
                <header>
                    <span class="welcome-chat-avatar" aria-hidden="true">✦</span>
                    <div>
                        <strong>喜喜 · 你的婚礼顾问</strong>
                        <small>{{ streaming ? '正在认真回复' : '● 在线，随时为你解答' }}</small>
                    </div>
                    <button class="welcome-chat-close" type="button" aria-label="关闭迎宾小助手" @click="setChatOpen(false)">
                        ×
                    </button>
                </header>

                <div ref="chatMessages" class="welcome-chat-messages" @scroll.passive="handleScroll">
                    <article
                        v-for="message in messages"
                        :key="message.id"
                        :class="message.type">
                        <span v-if="message.text">{{ message.text }}</span>
                        <i v-else class="welcome-typing-dots" aria-label="正在思考">
                            <b></b><b></b><b></b>
                        </i>
                    </article>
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

                <form @submit.prevent="sendMessage()">
                    <input
                        ref="inputElement"
                        v-model="messageInput"
                        type="text"
                        maxlength="300"
                        placeholder="问问婚礼流程、席位、礼金..."
                        autocomplete="off">
                    <button type="submit" :disabled="streaming" aria-label="发送">
                        ↑
                    </button>
                </form>
            </aside>
        </Transition>
        </div>
    </main>
</template>

<style scoped>
.welcome-page {
    position: relative;
    min-height: 100dvh;
    display: grid;
    place-items: center;
    overflow-x: hidden;
    padding: 28px 18px 110px;
    color: #3b252d;
    background:
        radial-gradient(circle at 50% 0, #fff, transparent 38rem),
        linear-gradient(155deg, #f8f3ff, #fff4f8 48%, #eef6ff);
}

.welcome-glow {
    position: fixed;
    border-radius: 50%;
    filter: blur(50px);
    pointer-events: none;
}

.welcome-glow-a {
    top: -8rem;
    left: -8rem;
    width: 25rem;
    height: 25rem;
    background: rgba(196, 165, 233, 0.28);
}

.welcome-glow-b {
    right: -8rem;
    bottom: -10rem;
    width: 28rem;
    height: 28rem;
    background: rgba(252, 185, 204, 0.24);
}

.welcome-stage {
    position: relative;
    z-index: 1;
    width: min(100%, 460px);
}

.welcome-phone {
    position: relative;
    width: 100%;
    display: grid;
    gap: 16px;
    padding: 18px 18px 96px;
    border: 1px solid rgba(136, 98, 144, 0.12);
    border-radius: 34px;
    background: rgba(255, 255, 255, 0.76);
    box-shadow: 0 28px 70px rgba(87, 55, 101, 0.17);
    backdrop-filter: blur(22px);
}

.welcome-brand {
    display: flex;
    align-items: center;
    gap: 9px;
    padding: 2px 4px;
}

.welcome-seal {
    width: 32px;
    height: 32px;
    display: grid;
    place-items: center;
    border-radius: 10px;
    color: #fff;
    background: linear-gradient(145deg, #7e75b8, #db6588);
    font-family: "KaiTi", serif;
}

.welcome-brand strong {
    flex: 1;
    font-size: 12px;
    letter-spacing: 0.1em;
}

.welcome-online {
    padding: 4px 8px;
    border-radius: 999px;
    color: #6e5e72;
    background: #f4eef8;
    font-size: 12px;
}

.welcome-hero {
    position: relative;
    min-height: 280px;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
    overflow: hidden;
    padding: 26px 22px;
    border-radius: 27px;
    color: #fff;
    background:
        linear-gradient(180deg, rgba(60, 30, 70, 0.32), rgba(60, 30, 70, 0.42)),
        radial-gradient(circle at 80% 20%, rgba(255, 255, 255, 0.24), transparent 9rem),
        linear-gradient(135deg, #de7ca8, #9e86cf 58%, #7a9bdc);
}

.welcome-hero::after {
    position: absolute;
    inset: auto -60px -75px auto;
    width: 210px;
    height: 210px;
    border: 1px solid rgba(255, 255, 255, 0.18);
    border-radius: 50%;
    content: "";
}

.welcome-hero-orbit {
    position: absolute;
    top: 22px;
    right: 20px;
    width: 130px;
    height: 130px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 50%;
}

.welcome-rings {
    position: absolute;
    top: 32px;
    right: 15px;
    width: 150px;
    fill: none;
    stroke: rgba(255, 255, 255, 0.5);
    stroke-width: 2.3;
}

.welcome-eyebrow {
    position: relative;
    z-index: 1;
    margin: 0 0 8px;
    font-size: 12px;
    letter-spacing: 0.2em;
    color: #fff;
}

.welcome-title {
    position: relative;
    z-index: 1;
    margin: 0;
    font-family: "STKaiti", "KaiTi", serif;
    font-size: clamp(2.15rem, 9vw, 3.25rem);
    font-weight: 500;
    line-height: 1.12;
}

.welcome-subtitle {
    position: relative;
    z-index: 1;
    margin: 12px 0 19px;
    color: rgba(255, 255, 255, 0.92);
    font-size: 12px;
}

.welcome-couple {
    position: relative;
    z-index: 1;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    padding: 10px 12px;
    border: 1px solid rgba(255, 255, 255, 0.2);
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.1);
    font-size: 12px;
    backdrop-filter: blur(8px);
}

.welcome-couple b {
    font-weight: 700;
}

.welcome-features {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
}

.welcome-features article {
    display: grid;
    justify-items: center;
    gap: 5px;
    padding: 13px 8px;
    border: 1px solid rgba(125, 89, 133, 0.1);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.78);
}

.feature-icon {
    width: 37px;
    height: 37px;
    display: grid;
    place-items: center;
    border-radius: 13px;
    color: #9e638c;
    background: #f8ecf6;
}

.feature-icon svg {
    width: 21px;
    fill: none;
    stroke: currentColor;
    stroke-width: 1.5;
    stroke-linecap: round;
    stroke-linejoin: round;
}

.welcome-features strong {
    font-size: 12px;
}

.welcome-features small {
    color: #6e5a73;
    font-size: 12px;
}

.welcome-countdown {
    position: relative;
    display: flex;
    align-items: center;
    justify-content: space-between;
    overflow: hidden;
    padding: 17px 18px;
    border-radius: 20px;
    color: #634d68;
    background: linear-gradient(120deg, #f7f0fa, #fff4f7);
}

.welcome-countdown span,
.welcome-countdown small {
    color: #6e5e72;
    font-size: 12px;
}

.welcome-countdown strong {
    display: block;
    margin: 2px 0;
    color: #8a5a88;
    font-size: 35px;
    line-height: 1;
}

.welcome-countdown small {
    margin-left: 4px;
    font-size: 12px;
}

.welcome-countdown p {
    margin: 0;
    color: #6a5a6e;
    font-size: 12px;
}

.countdown-orbit {
    width: 65px;
    height: 65px;
    border: 1px solid rgba(155, 119, 166, 0.18);
    border-radius: 50%;
    box-shadow: 0 0 0 15px rgba(155, 119, 166, 0.05);
}

.joy-gate {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 12px;
    min-height: 52px;
    border-radius: 999px;
    color: #fff;
    background: linear-gradient(135deg, #e2678b, #ae78c5 58%, #7d9bdc);
    box-shadow: 0 14px 28px rgba(170, 91, 145, 0.23);
    font-size: 13px;
    font-weight: 800;
    text-decoration: none;
    transition: transform 180ms ease, box-shadow 180ms ease;
}

.joy-gate:hover,
.joy-gate:focus-visible {
    outline: none;
    transform: translateY(-2px) scale(1.01);
    box-shadow: 0 18px 34px rgba(170, 91, 145, 0.3);
}

.welcome-login-hint {
    margin: -7px 0 0;
    color: #6e5e72;
    font-size: 12px;
    text-align: center;
}

.welcome-ai-fab {
    position: absolute;
    right: 18px;
    bottom: 25px;
    z-index: 40;
    width: 64px;
    height: 64px;
    display: grid;
    place-items: center;
    border: 1px solid rgba(255, 255, 255, 0.72);
    border-radius: 50%;
    color: #fff;
    background: linear-gradient(145deg, #e26d91, #9776cd);
    box-shadow: 0 18px 34px rgba(123, 73, 139, 0.32);
    cursor: pointer;
    transition:
        transform 180ms ease,
        box-shadow 180ms ease;
}

.welcome-ai-fab:hover,
.welcome-ai-fab:focus-visible {
    outline: none;
    transform: translateY(-2px);
    box-shadow: 0 22px 42px rgba(123, 73, 139, 0.4);
}

.welcome-ai-fab svg {
    width: 31px;
    fill: currentColor;
}

.welcome-fab-glow {
    position: absolute;
    inset: -9px;
    border: 1px solid rgba(185, 121, 189, 0.2);
    border-radius: 50%;
    animation: welcome-fab-pulse 2.4s ease-out infinite;
}

.welcome-fab-label {
    position: absolute;
    right: 70px;
    padding: 6px 10px;
    border-radius: 999px;
    color: #725476;
    background: rgba(255, 255, 255, 0.9);
    box-shadow: 0 7px 18px rgba(98, 70, 108, 0.14);
    font-size: 12px;
    white-space: nowrap;
}

.welcome-chat-panel {
    position: absolute;
    right: 14px;
    bottom: 102px;
    z-index: 45;
    width: min(420px, calc(100vw - 28px));
    height: min(640px, calc(100dvh - 130px));
    display: grid;
    grid-template-rows: auto minmax(0, 1fr) auto auto;
    overflow: hidden;
    border: 1px solid rgba(136, 98, 144, 0.18);
    border-radius: 26px;
    background: rgba(255, 252, 255, 0.95);
    box-shadow: 0 30px 70px rgba(66, 41, 75, 0.28);
    backdrop-filter: blur(18px);
}

.welcome-chat-panel.vue-welcome-chat-panel {
    left: auto;
    display: grid;
    opacity: 1;
    visibility: visible;
    transform: none;
}

.welcome-chat-panel > header {
    display: flex;
    align-items: center;
    gap: 11px;
    padding: 15px 16px;
    border-bottom: 1px solid rgba(136, 98, 144, 0.1);
}

.welcome-chat-avatar {
    width: 39px;
    height: 39px;
    display: grid;
    place-items: center;
    border-radius: 13px;
    color: #fff;
    background: linear-gradient(145deg, #e16b8e, #9579ca);
}

.welcome-chat-panel header div {
    flex: 1;
}

.welcome-chat-panel header strong,
.welcome-chat-panel header small {
    display: block;
}

.welcome-chat-panel header strong {
    color: #4c394f;
    font-size: 12px;
}

.welcome-chat-panel header small {
    margin-top: 3px;
    color: #6e5a73;
    font-size: 12px;
}

.welcome-chat-close {
    position: relative;
    width: 34px;
    height: 34px;
    border: 1px solid rgba(136, 98, 144, 0.14);
    border-radius: 50%;
    color: #8c7291;
    background: #faf4fb;
    cursor: pointer;
}

.welcome-chat-close::before {
    position: absolute;
    inset: -5px;
    content: "";
}

.vue-welcome-chat-panel .welcome-chat-close {
    color: #8c7291;
    background: #faf4fb;
}

.welcome-chat-messages {
    display: flex;
    flex-direction: column;
    gap: 10px;
    padding: 15px;
    overflow-y: auto;
}

.welcome-chat-messages article {
    max-width: 88%;
    padding: 10px 12px;
    border-radius: 16px;
    font-size: 12px;
    line-height: 1.65;
}

.welcome-chat-messages article.bot {
    align-self: flex-start;
    border-bottom-left-radius: 5px;
    color: #554357;
    background: #f4eef7;
}

.welcome-chat-messages article.user {
    align-self: flex-end;
    border-bottom-right-radius: 5px;
    color: #fff;
    background: #d6678b;
}

.welcome-chat-jump {
    align-self: center;
    padding: 5px 10px;
    border: 1px solid rgba(136, 98, 144, 0.16);
    border-radius: 999px;
    color: #846a8b;
    background: #fff;
    font-size: 12px;
}

.welcome-typing-dots {
    display: inline-flex;
    gap: 4px;
}

.welcome-typing-dots b {
    width: 5px;
    height: 5px;
    border-radius: 50%;
    background: #ce6488;
    animation: welcome-dot 1s ease-in-out infinite;
}

.welcome-typing-dots b:nth-child(2) {
    animation-delay: 0.15s;
}

.welcome-typing-dots b:nth-child(3) {
    animation-delay: 0.3s;
}

.welcome-quick-prompts {
    display: flex;
    gap: 6px;
    padding: 0 14px 9px;
    overflow-x: auto;
}

.welcome-quick-prompts button {
    flex: 0 0 auto;
    padding: 6px 9px;
    border: 1px solid rgba(136, 98, 144, 0.12);
    border-radius: 999px;
    color: #806685;
    background: #faf5fb;
    font-size: 12px;
}

.welcome-chat-panel form {
    display: flex;
    gap: 8px;
    padding: 12px;
    border-top: 1px solid rgba(136, 98, 144, 0.1);
}

.welcome-chat-panel input {
    min-width: 0;
    flex: 1;
    min-height: 42px;
    padding: 0 11px;
    border: 1px solid rgba(136, 98, 144, 0.14);
    border-radius: 13px;
    color: #4d3d50;
    background: #faf7fb;
    outline: none;
}

.welcome-chat-panel form button {
    width: 44px;
    height: 44px;
    border: 0;
    border-radius: 13px;
    color: #fff;
    background: linear-gradient(145deg, #df6a8d, #9878ca);
    font-size: 18px;
}

.welcome-chat-enter-active,
.welcome-chat-leave-active {
    transition:
        opacity 180ms ease,
        transform 220ms ease;
}

.welcome-chat-enter-from,
.welcome-chat-leave-to {
    opacity: 0;
    transform: translateY(18px) scale(0.98);
}

@keyframes welcome-fab-pulse {
    to {
        opacity: 0;
        transform: scale(1.25);
    }
}

@keyframes welcome-dot {
    50% {
        opacity: 0.35;
        transform: translateY(-3px);
    }
}

@media (max-width: 520px) {
    .welcome-page {
        padding: 12px 10px 98px;
    }

    .welcome-phone {
        gap: 13px;
        padding: 12px;
        border-radius: 28px;
    }

    .welcome-hero {
        min-height: 255px;
        padding: 21px 18px;
        border-radius: 23px;
    }

    .welcome-ai-fab {
        position: fixed;
        z-index: 40;
        right: 18px;
        bottom: 20px;
        width: 58px;
        height: 58px;
    }

    .welcome-chat-panel {
        position: fixed;
        right: 10px;
        bottom: 88px;
        left: 10px;
        width: auto;
        height: min(72dvh, 630px);
    }

    .welcome-chat-panel.vue-welcome-chat-panel {
        right: 10px;
        bottom: 88px;
        left: 10px;
        width: auto;
        height: min(72dvh, 630px);
    }
}

@media (prefers-reduced-motion: reduce) {
    .welcome-fab-glow,
    .welcome-typing-dots b {
        animation: none;
    }
}
</style>
