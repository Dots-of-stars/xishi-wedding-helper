<script setup lang="ts">
import {
    nextTick,
    onBeforeUnmount,
    onMounted,
    ref
} from 'vue';
import { storeToRefs } from 'pinia';
import { useGameStore } from '../../stores/games';
import { useSseStream } from '../../composables/useSseStream';
import { useSmartScroll } from '../../composables/useSmartScroll';
import type { GameItem } from '../../types/api';

const gameStore = useGameStore();
const { games, loading, error } = storeToRefs(gameStore);
const dialog = ref<HTMLDialogElement | null>(null);
const activeGame = ref<GameItem | null>(null);
const style = ref('欢快热闹');
const story = ref('');
const resultText = ref('');
const resultTitle = ref('游戏规则');
const resultStatus = ref('可直接语音播报');
const speaking = ref(false);
const resultTextElement = ref<HTMLElement | null>(null);
const {
    streaming: generating,
    start: startStream
} = useSseStream();
const {
    showJumpButton,
    handleScroll,
    scrollToLatest
} = useSmartScroll(resultTextElement);

function gameMark(index: number): string {
    return ['音', '趣', '礼', '乐', '喜'][index % 5];
}

function joinTags(tags?: string | null): string {
    return (tags || '婚礼互动').split(',').filter(Boolean).join(' · ');
}

async function openGame(game: GameItem): Promise<void> {
    activeGame.value = game;
    resultText.value = game.rules || '暂无游戏规则';
    resultTitle.value = '游戏规则';
    resultStatus.value = '可直接语音播报';
    story.value = '';
    style.value = '欢快热闹';
    stopSpeech();
    await nextTick();
    if (dialog.value && !dialog.value.open) {
        dialog.value.showModal();
    }
}

function closeGame(): void {
    stopSpeech();
    dialog.value?.close();
}

async function generateHostScript(): Promise<void> {
    if (!activeGame.value || generating.value) {
        return;
    }
    stopSpeech();
    resultTitle.value = 'AI 主持词';
    resultStatus.value = '正在捕捉婚礼画面...';
    resultText.value = '';
    let received = false;

    try {
        await startStream({
            url: '/api/ai/host-script',
            method: 'POST',
            body: {
                gameName: activeGame.value.name,
                style: style.value,
                story: story.value.trim(),
                rules: activeGame.value.rules || ''
            },
            onRetry() {
                received = false;
                resultText.value = '连接中断，正在重新生成...';
                resultStatus.value = '正在重新连接';
            },
            onBatch(text) {
                if (!received) {
                    received = true;
                    resultText.value = '';
                }
                resultText.value += text;
                void scrollToLatest();
            }
        });
        resultStatus.value = received
            ? '主持词已生成，可以播报'
            : 'AI 暂时没有生成主持词';
        if (!received) {
            resultText.value = 'AI 暂时没有生成主持词，请稍后重试。';
        }
    } catch (generateError) {
        resultStatus.value = '生成失败';
        if (!resultText.value) {
            resultText.value = generateError instanceof Error
                ? generateError.message
                : '生成失败，请稍后重试';
        }
    } finally {
        await scrollToLatest();
    }
}

function stopSpeech(): void {
    if ('speechSynthesis' in window) {
        window.speechSynthesis.cancel();
    }
    speaking.value = false;
}

function speakResult(): void {
    const text = resultText.value.trim();
    if (!text) {
        resultStatus.value = '请先生成主持词';
        return;
    }
    if (!('speechSynthesis' in window) || !('SpeechSynthesisUtterance' in window)) {
        resultStatus.value = '当前浏览器不支持语音播报';
        return;
    }
    stopSpeech();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = 'zh-CN';
    utterance.rate = 0.95;
    utterance.onend = () => {
        speaking.value = false;
    };
    utterance.onerror = () => {
        speaking.value = false;
    };
    speaking.value = true;
    window.speechSynthesis.speak(utterance);
}

onMounted(gameStore.load);

onBeforeUnmount(() => {
    stopSpeech();
});
</script>

<template>
    <div class="game-center">
        <header class="game-intro">
            <div>
                <span>AI DIRECTOR STUDIO</span>
                <h2>婚礼互动游戏与主持词工坊</h2>
                <p>从真实游戏库选择环节，再让 AI 根据爱情故事生成一段有画面感的串场词。</p>
            </div>
        </header>

        <div v-if="loading" class="game-grid">
            <article v-for="index in 5" :key="index" class="game-skeleton"></article>
        </div>
        <div v-else-if="error" class="game-empty">
            <strong>游戏加载失败</strong>
            <p>{{ error }}</p>
            <button type="button" class="ghost" @click="gameStore.load">重新加载</button>
        </div>
        <div v-else-if="games.length === 0" class="game-empty">
            <strong>暂时没有可用游戏</strong>
            <p>请稍后再来挑选互动环节。</p>
        </div>
        <div v-else class="game-grid">
            <button
                v-for="(game, index) in games"
                :key="game.id"
                class="game-card"
                type="button"
                @click="openGame(game)">
                <span class="game-mark" aria-hidden="true">{{ gameMark(index) }}</span>
                <span class="game-tag">{{ joinTags(game.tags) }}</span>
                <strong>{{ game.name }}</strong>
                <p>{{ game.rules }}</p>
                <small>
                    {{ game.minPeople }}–{{ game.maxPeople }} 人
                    · {{ game.durationMin }} 分钟
                </small>
                <span class="game-open-hint">点击定制主持词</span>
            </button>
        </div>

        <dialog ref="dialog" class="game-dialog" @cancel.prevent="closeGame">
            <div v-if="activeGame" class="game-dialog-shell">
                <button class="dialog-close" type="button" aria-label="关闭" @click="closeGame">×</button>
                <header>
                    <span class="game-dialog-mark">{{ activeGame.name.slice(0, 1) }}</span>
                    <div>
                        <span>AI 智能导演工具包</span>
                        <h2>{{ activeGame.name }}</h2>
                    </div>
                </header>

                <section class="game-info">
                    <div>
                        <span>所需道具</span>
                        <p>{{ activeGame.props || '无需特殊道具' }}</p>
                    </div>
                    <div>
                        <span>游戏规则</span>
                        <p>{{ activeGame.rules || '暂无游戏规则' }}</p>
                    </div>
                </section>

                <section class="game-config">
                    <label>
                        <span>选择主持风格</span>
                        <select v-model="style">
                            <option value="欢快热闹">欢快热闹</option>
                            <option value="走心催泪">走心催泪</option>
                            <option value="高级唯美">高级唯美</option>
                        </select>
                    </label>
                    <label>
                        <span>写下新人的小故事（选填）</span>
                        <textarea
                            v-model="story"
                            maxlength="500"
                            placeholder="例如：相恋5年，异地恋，今天终于修成正果" />
                    </label>
                    <div class="game-actions">
                        <button class="primary" type="button" :disabled="generating" @click="generateHostScript">
                            {{ generating ? '正在撰写...' : 'AI 生成主持词' }}
                        </button>
                        <button class="ghost" type="button" :disabled="generating" @click="speakResult">
                            {{ speaking ? '正在播报...' : '语音播报' }}
                        </button>
                    </div>
                </section>

                <section class="game-result">
                    <header>
                        <h3>{{ resultTitle }}</h3>
                        <span>{{ resultStatus }}</span>
                    </header>
                    <button
                        v-if="showJumpButton"
                        class="game-result-jump"
                        type="button"
                        @click="scrollToLatest(true)">
                        回到最新
                    </button>
                    <p ref="resultTextElement" @scroll.passive="handleScroll">{{ resultText }}</p>
                </section>
            </div>
        </dialog>
    </div>
</template>

<style scoped>
.game-center {
    display: grid;
    gap: 20px;
    max-width: 920px;
    margin: 0 auto;
    padding-bottom: 92px;
}

.game-intro span {
    color: var(--app-primary);
    font-size: 12px;
    letter-spacing: 0.18em;
}

.game-intro h2 {
    margin: 6px 0;
    color: var(--app-text);
    font-family: "KaiTi", serif;
    font-size: clamp(1.8rem, 4vw, 2.6rem);
    font-weight: 500;
}

.game-intro p {
    margin: 0;
    color: var(--app-muted);
}

.game-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 16px;
}

.game-card {
    position: relative;
    display: grid;
    align-content: start;
    gap: 12px;
    min-height: 250px;
    padding: 24px;
    overflow: hidden;
    border: 1px solid var(--app-line);
    border-radius: 22px;
    color: var(--app-text);
    text-align: left;
    background: var(--app-surface);
    box-shadow: 0 13px 34px var(--app-shadow);
    cursor: pointer;
    transition: 180ms ease;
}

.game-card:hover {
    transform: translateY(-4px);
    box-shadow: 0 20px 42px var(--app-shadow-strong);
}

.game-mark {
    width: 54px;
    height: 54px;
    display: grid;
    place-items: center;
    border-radius: 18px;
    color: var(--app-primary-ink);
    background: var(--app-primary-soft);
    font-family: "KaiTi", serif;
    font-size: 28px;
}

.game-tag {
    position: absolute;
    top: 24px;
    right: 24px;
    color: var(--app-primary);
    font-size: 12px;
}

.game-card strong {
    font-size: 22px;
}

.game-card p {
    display: -webkit-box;
    overflow: hidden;
    margin: 0;
    color: var(--app-muted);
    line-height: 1.7;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 3;
}

.game-card small {
    color: var(--app-muted);
}

.game-open-hint {
    margin-top: auto;
    color: var(--app-primary);
    font-size: 12px;
    font-weight: 700;
}

.game-skeleton {
    min-height: 250px;
    border-radius: 22px;
    background: linear-gradient(90deg, var(--app-surface-2), var(--app-surface), var(--app-surface-2));
    background-size: 200% 100%;
    animation: skeleton 1.2s linear infinite;
}

.game-empty {
    min-height: 260px;
    display: grid;
    place-items: center;
    align-content: center;
    gap: 10px;
    padding: 30px;
    border: 1px dashed var(--app-line-strong);
    border-radius: 22px;
    color: var(--app-muted);
    text-align: center;
}

.game-dialog {
    width: min(96vw, 900px);
    max-height: 92vh;
    padding: 0;
    overflow: auto;
    border: 0;
    border-radius: 26px;
    background: transparent;
}

.game-dialog::backdrop {
    background: color-mix(in srgb, var(--app-text) 52%, transparent);
    backdrop-filter: blur(6px);
}

.game-dialog-shell {
    position: relative;
    display: grid;
    gap: 20px;
    padding: clamp(22px, 4vw, 38px);
    border: 1px solid var(--app-line);
    color: var(--app-text);
    background:
        radial-gradient(circle at 90% 0, color-mix(in srgb, var(--app-primary) 10%, transparent), transparent 15rem),
        var(--app-surface);
}

.dialog-close {
    position: absolute;
    top: 18px;
    right: 18px;
    width: 38px;
    height: 38px;
    border: 1px solid var(--app-line-strong);
    border-radius: 50%;
    color: var(--app-primary);
    background: var(--app-surface);
    cursor: pointer;
}

.game-dialog-shell > header {
    display: flex;
    align-items: center;
    gap: 14px;
    padding-right: 52px;
}

.game-dialog-shell > header > div > span {
    color: var(--app-primary);
    font-size: 12px;
    letter-spacing: 0.16em;
}

.game-dialog-shell h2 {
    margin: 5px 0 0;
    font-family: "KaiTi", serif;
    font-size: clamp(1.8rem, 4vw, 2.7rem);
    font-weight: 500;
    color: var(--app-text);
}

.game-dialog-mark {
    width: 60px;
    height: 60px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 19px;
    color: var(--app-primary-ink);
    background: var(--app-primary-soft);
    font-family: "KaiTi", serif;
    font-size: 30px;
}

.game-info {
    display: grid;
    grid-template-columns: 0.8fr 1.2fr;
    gap: 12px;
}

.game-info > div {
    padding: 17px;
    border-radius: 16px;
    background: var(--app-surface-2);
}

.game-info span,
.game-config label > span {
    color: var(--app-muted);
    font-size: 12px;
}

.game-info p {
    margin: 8px 0 0;
    color: var(--app-text);
    line-height: 1.7;
}

.game-config {
    display: grid;
    grid-template-columns: 0.45fr 1fr;
    gap: 14px;
}

.game-config label {
    display: grid;
    gap: 7px;
}

.game-config select,
.game-config textarea {
    min-height: 46px;
    padding: 11px 13px;
    border: 1px solid var(--app-line-strong);
    border-radius: 12px;
    color: var(--app-text);
    background: var(--app-surface-2);
}

.game-config textarea {
    min-height: 92px;
    resize: vertical;
}

.game-actions {
    grid-column: 1 / -1;
    display: flex;
    gap: 10px;
}

.primary,
.ghost {
    min-height: 46px;
    padding: 0 18px;
    border-radius: 13px;
    font-weight: 700;
    cursor: pointer;
}

.primary {
    border: 0;
    color: var(--app-hero-text);
    background: var(--app-primary);
    box-shadow: 0 9px 20px color-mix(in srgb, var(--app-primary) 22%, transparent);
}

.ghost {
    border: 1px solid var(--app-line-strong);
    color: var(--app-primary-ink);
    background: var(--app-surface);
}

.game-result {
    padding: 20px;
    border: 1px solid var(--app-line);
    border-radius: 18px;
    background: var(--app-surface);
}

.game-result header {
    display: flex;
    justify-content: space-between;
    gap: 12px;
}

.game-result h3 {
    margin: 0;
    color: var(--app-text);
}

.game-result header span {
    color: var(--app-primary);
    font-size: 12px;
}

.game-result p {
    max-height: 280px;
    margin: 14px 0 0;
    overflow: auto;
    color: var(--app-text);
    line-height: 1.9;
    white-space: pre-wrap;
}

.game-result {
    position: relative;
}

.game-result-jump {
    position: absolute;
    right: 24px;
    bottom: 22px;
    padding: 7px 12px;
    border: 1px solid var(--app-line-strong);
    border-radius: 999px;
    color: var(--app-primary-ink);
    background: var(--app-surface);
    box-shadow: 0 8px 20px var(--app-shadow);
    cursor: pointer;
}

@keyframes skeleton {
    to {
        background-position: -200% 0;
    }
}

@media (max-width: 980px) {
    .game-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 680px) {
    .game-grid,
    .game-info,
    .game-config {
        grid-template-columns: 1fr;
    }

    .game-actions {
        display: grid;
        grid-template-columns: 1fr;
    }
}
</style>
