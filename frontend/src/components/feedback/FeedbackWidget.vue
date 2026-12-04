<script setup lang="ts">
import { nextTick, ref } from 'vue';
import { useRoute } from 'vue-router';
import { submitFeedback } from '../../api/feedback';

const route = useRoute();
const dialog = ref<HTMLDialogElement | null>(null);
const messageInput = ref<HTMLTextAreaElement | null>(null);
const rating = ref(5);
const message = ref('');
const error = ref('');
const success = ref('');
const submitting = ref(false);

async function open(): Promise<void> {
    error.value = '';
    success.value = '';
    await nextTick();
    if (dialog.value && !dialog.value.open) {
        dialog.value.showModal();
        await nextTick();
        messageInput.value?.focus();
    }
}

function close(): void {
    dialog.value?.close();
}

async function submit(): Promise<void> {
    if (!message.value.trim()) {
        error.value = '请写下你遇到的问题或建议';
        return;
    }
    error.value = '';
    submitting.value = true;
    try {
        await submitFeedback({
            page: route.path,
            rating: rating.value,
            message: message.value.trim()
        });
        success.value = '感谢反馈，我们已经收到';
        message.value = '';
    } catch (submitError) {
        error.value = submitError instanceof Error ? submitError.message : '反馈提交失败';
    } finally {
        submitting.value = false;
    }
}
</script>

<template>
    <button class="feedback-trigger" type="button" @click="open">
        意见反馈
    </button>

    <Teleport to="body">
        <dialog ref="dialog" class="feedback-dialog" @cancel.prevent="close">
            <form @submit.prevent="submit">
                <button class="feedback-close" type="button" aria-label="关闭" @click="close">×</button>
                <span class="feedback-kicker">YOUR FEEDBACK</span>
                <h2>让囍事帮更好用</h2>
                <p>反馈会绑定当前页面，不会公开展示。</p>

                <div class="feedback-stars" role="group" aria-label="满意度评分">
                    <button
                        v-for="value in 5"
                        :key="value"
                        type="button"
                        :class="{ 'is-active': value <= rating }"
                        :aria-label="`${value} 分`"
                        @click="rating = value">
                        {{ value }}
                    </button>
                </div>

                <textarea
                    ref="messageInput"
                    v-model="message"
                    maxlength="1000"
                    placeholder="例如：希望礼金记录可以打印，或哪个按钮不太好点..." />
                <p v-if="error" class="feedback-error" role="alert">{{ error }}</p>
                <p v-if="success" class="feedback-success" role="status">{{ success }}</p>
                <button class="feedback-submit" type="submit" :disabled="submitting">
                    {{ submitting ? '正在提交...' : '提交反馈' }}
                </button>
            </form>
        </dialog>
    </Teleport>
</template>

<style scoped>
.feedback-trigger {
    min-height: 42px;
    border: 1px solid color-mix(in srgb, currentColor 18%, transparent);
    border-radius: 13px;
    color: currentColor;
    background: color-mix(in srgb, var(--app-surface, #fff) 18%, transparent);
    cursor: pointer;
}

.feedback-trigger:hover {
    background: color-mix(in srgb, var(--app-surface, #fff) 34%, transparent);
}

.feedback-dialog {
    width: min(92vw, 470px);
    padding: 0;
    border: 0;
    border-radius: 24px;
    background: transparent;
}

.feedback-dialog::backdrop {
    background: color-mix(in srgb, var(--app-text, #290c12) 48%, transparent);
    backdrop-filter: blur(6px);
}

.feedback-dialog form {
    position: relative;
    display: grid;
    gap: 13px;
    padding: 30px;
    border-radius: 24px;
    border: 1px solid var(--app-line, rgba(90, 55, 80, 0.12));
    color: var(--app-text, #401c19);
    background:
        radial-gradient(circle at 92% 0, color-mix(in srgb, var(--app-primary, #c62828) 10%, transparent), transparent 13rem),
        var(--app-surface, #fffaf5);
}

.feedback-close {
    position: absolute;
    top: 15px;
    right: 15px;
    width: 36px;
    height: 36px;
    border: 1px solid var(--app-line-strong, rgba(142, 0, 0, 0.14));
    border-radius: 50%;
    color: var(--app-primary, #8e0000);
    background: var(--app-surface, #fff);
    cursor: pointer;
}

.feedback-kicker {
    color: var(--app-primary, #a5683f);
    font-size: 12px;
    letter-spacing: 0.16em;
}

.feedback-dialog h2 {
    margin: 0;
    color: var(--app-text, #401c19);
    font-family: "KaiTi", serif;
    font-size: 30px;
    font-weight: 500;
}

.feedback-dialog p {
    margin: 0;
    color: var(--app-muted, #82675f);
}

.feedback-stars {
    display: flex;
    gap: 7px;
}

.feedback-stars button {
    width: 42px;
    height: 42px;
    border: 1px solid var(--app-line-strong, #e4d5ce);
    border-radius: 13px;
    color: var(--app-muted, #9d7e74);
    background: var(--app-surface-2, #fff);
    font-weight: 800;
    cursor: pointer;
}

.feedback-stars button.is-active {
    color: var(--app-primary-ink, #7d0911);
    border-color: var(--app-primary, #e1b94f);
    background: var(--app-primary-soft, #f6d67d);
}

.feedback-dialog textarea {
    min-height: 120px;
    padding: 12px 13px;
    border: 1px solid var(--app-line-strong, #e4d5ce);
    border-radius: 13px;
    resize: vertical;
    color: var(--app-text, #401c19);
    background: var(--app-surface-2, #fff);
}

.feedback-error {
    color: #b71c1c !important;
}

.feedback-success {
    color: #2e7d32 !important;
}

.feedback-submit {
    min-height: 46px;
    border: 0;
    border-radius: 13px;
    color: var(--app-hero-text, #fff8df);
    background: var(--app-primary, #c62828);
    font-weight: 700;
    cursor: pointer;
}
</style>
