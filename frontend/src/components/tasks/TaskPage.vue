<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { storeToRefs } from 'pinia';
import { useTaskStore } from '../../stores/tasks';
import { useSharedNow } from '../../composables/useSharedNow';
import { useVoiceInput } from '../../composables/useVoiceInput';
import { formatCountdown } from '../../utils/format';
import TaskCard from './TaskCard.vue';
import type { TaskItem } from '../../types/api';
import type { TaskFilter } from '../../stores/tasks';

const taskStore = useTaskStore();
const {
    filter,
    loading,
    error,
    filteredTasks,
    stats,
    urgentTask,
    pendingIds
} = storeToRefs(taskStore);
const now = useSharedNow();
const voice = useVoiceInput();
const createOpen = ref(false);
const formError = ref('');
const submitting = ref(false);
const form = reactive({
    title: '',
    dueTime: ''
});

const urgentText = computed(() => {
    if (!urgentTask.value?.dueTime) {
        return '';
    }
    const remaining = new Date(urgentTask.value.dueTime).getTime() - now.value;
    if (remaining <= 0) {
        return `您的【${urgentTask.value.title}】任务已超时，请抓紧处理！`;
    }
    return `您的【${urgentTask.value.title}】任务仅剩 ${formatCountdown(remaining)}，请抓紧！`;
});

async function submitTask(): Promise<void> {
    const title = form.title.trim();
    if (!title) {
        formError.value = '请输入任务标题';
        return;
    }
    formError.value = '';
    submitting.value = true;
    try {
        await taskStore.add({
            title,
            dueTime: form.dueTime || null
        });
        form.title = '';
        form.dueTime = '';
        createOpen.value = false;
    } catch (submitError) {
        formError.value = submitError instanceof Error ? submitError.message : '任务创建失败';
    } finally {
        submitting.value = false;
    }
}

async function completeTask(task: TaskItem): Promise<void> {
    try {
        await taskStore.complete(task);
    } catch (completeError) {
        formError.value = completeError instanceof Error
            ? completeError.message
            : '任务状态更新失败';
    }
}

function setFilter(value: TaskFilter): void {
    filter.value = value;
}

function startVoiceInput(): void {
    createOpen.value = true;
    voice.start((text) => {
        form.title = [form.title.trim(), text].filter(Boolean).join(' ');
    });
    if (!voice.supported) {
        formError.value = voice.error.value;
    }
}

onMounted(taskStore.load);
</script>

<template>
    <div class="task-page">
        <section v-if="urgentTask" class="urgent-banner" role="alert">
            <span aria-hidden="true">急</span>
            <div>
                <strong>{{ urgentText }}</strong>
                <small>请优先处理 24 小时内到期的任务</small>
            </div>
        </section>

        <section class="task-toolbar">
            <div class="stats">
                <article><span>全部任务</span><strong>{{ stats.total }}</strong></article>
                <article class="pending"><span>待处理</span><strong>{{ stats.pending }}</strong></article>
                <article class="done"><span>已完成</span><strong>{{ stats.done }}</strong></article>
            </div>
            <div class="toolbar-actions">
                <button class="ghost" type="button" @click="taskStore.load">刷新任务</button>
                <button class="primary" type="button" @click="createOpen = !createOpen">新增任务</button>
            </div>
        </section>

        <Transition name="form-drop">
            <form v-if="createOpen" class="create-task" @submit.prevent="submitTask">
                <label>
                    <span>任务标题</span>
                    <div class="task-title-input">
                        <input v-model="form.title" type="text" maxlength="255" placeholder="例如：确认接亲车队">
                        <button
                            class="voice-input"
                            type="button"
                            :disabled="!voice.supported || voice.listening.value"
                            :title="voice.supported ? '语音输入任务标题' : '当前浏览器不支持语音输入'"
                            @click="startVoiceInput">
                            {{ voice.listening.value ? '聆听中' : '语音' }}
                        </button>
                    </div>
                </label>
                <label>
                    <span>截止时间（选填）</span>
                    <input v-model="form.dueTime" type="datetime-local">
                </label>
                <button class="primary" type="submit" :disabled="submitting">
                    {{ submitting ? '保存中...' : '创建任务' }}
                </button>
            </form>
        </Transition>

        <p v-if="voice.error.value" class="page-error" role="status">{{ voice.error.value }}</p>

        <p v-if="formError" class="page-error" role="alert">{{ formError }}</p>

        <div class="filter-row" role="group" aria-label="任务筛选">
            <button
                type="button"
                :class="{ 'is-active': filter === 'ALL' }"
                @click="setFilter('ALL')">
                全部
            </button>
            <button
                type="button"
                :class="{ 'is-active': filter === 'TODO' }"
                @click="setFilter('TODO')">
                待处理
            </button>
            <button
                type="button"
                :class="{ 'is-active': filter === 'DONE' }"
                @click="setFilter('DONE')">
                已完成
            </button>
        </div>

        <div v-if="loading" class="task-grid" aria-label="正在加载任务">
            <div v-for="index in 6" :key="index" class="task-skeleton">
                <span></span><span></span><span></span>
            </div>
        </div>

        <div v-else-if="error" class="empty-state">
            <strong>任务加载失败</strong>
            <p>{{ error }}</p>
            <button class="ghost" type="button" @click="taskStore.load">重新加载</button>
        </div>

        <div v-else-if="filteredTasks.length === 0" class="empty-state">
            <strong>当前没有符合条件的任务</strong>
            <p>可以从“新增任务”开始安排下一件喜事。</p>
        </div>

        <div v-else class="task-grid">
            <TaskCard
                v-for="task in filteredTasks"
                :key="task.id"
                :task="task"
                :now="now"
                :pending="pendingIds.has(task.id)"
                @complete="completeTask" />
        </div>
    </div>
</template>

<style scoped>
.task-page {
    display: grid;
    gap: 20px;
}

.urgent-banner {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 18px 20px;
    border: 1px solid rgba(183, 28, 28, 0.18);
    border-radius: 18px;
    color: #fff;
    background: linear-gradient(120deg, #c62828, #8e0000);
    box-shadow: 0 16px 36px rgba(142, 0, 0, 0.18);
}

.urgent-banner > span {
    width: 42px;
    height: 42px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 14px;
    color: #8e0000;
    background: #ffe49b;
    font-family: "KaiTi", serif;
    font-size: 24px;
}

.urgent-banner strong,
.urgent-banner small {
    display: block;
}

.urgent-banner small {
    margin-top: 4px;
    color: rgba(255, 255, 255, 0.72);
}

.task-toolbar {
    display: flex;
    align-items: stretch;
    justify-content: space-between;
    gap: 18px;
}

.stats {
    display: grid;
    flex: 1;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 12px;
}

.stats article {
    padding: 16px 18px;
    border: 1px solid rgba(139, 92, 52, 0.1);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.85);
}

.stats span,
.stats strong {
    display: block;
}

.stats span {
    color: #84665e;
    font-size: 12px;
}

.stats strong {
    margin-top: 6px;
    color: #401c19;
    font-size: 26px;
}

.stats .pending strong {
    color: #d32f2f;
}

.stats .done strong {
    color: #2e7d32;
}

.toolbar-actions {
    display: flex;
    align-items: stretch;
    gap: 10px;
}

.primary,
.ghost {
    min-height: 46px;
    padding: 0 18px;
    border-radius: 14px;
    font-weight: 700;
    cursor: pointer;
}

.primary {
    border: 0;
    color: #fff8df;
    background: linear-gradient(135deg, #c62828, #8e0000);
}

.ghost {
    border: 1px solid rgba(142, 0, 0, 0.16);
    color: #8e0000;
    background: #fff;
}

.create-task {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(200px, 0.45fr) auto;
    gap: 14px;
    padding: 20px;
    border: 1px solid rgba(139, 92, 52, 0.1);
    border-radius: 20px;
    background: #fff;
    box-shadow: 0 12px 30px rgba(81, 42, 25, 0.07);
}

.create-task label {
    display: grid;
    gap: 7px;
}

.create-task span {
    color: #75554d;
    font-size: 12px;
}

.create-task input {
    min-height: 44px;
    padding: 0 13px;
    border: 1px solid #e4d5ce;
    border-radius: 12px;
    color: #401c19;
    background: #fffdfb;
}

.task-title-input {
    display: flex;
    gap: 8px;
}

.task-title-input input {
    min-width: 0;
    flex: 1;
}

.voice-input {
    min-width: 72px;
    border: 1px solid rgba(142, 0, 0, 0.16);
    border-radius: 12px;
    color: #8e0000;
    background: #fff7f4;
    font-weight: 700;
    cursor: pointer;
}

.voice-input:disabled {
    opacity: 0.45;
    cursor: not-allowed;
}

.filter-row {
    display: flex;
    gap: 8px;
}

.filter-row button {
    min-height: 40px;
    padding: 0 16px;
    border: 1px solid rgba(142, 0, 0, 0.14);
    border-radius: 999px;
    color: #75554d;
    background: rgba(255, 255, 255, 0.7);
    cursor: pointer;
}

.filter-row button.is-active {
    color: #fff;
    border-color: #b71c1c;
    background: #b71c1c;
}

.task-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 18px;
}

.task-skeleton {
    min-height: 230px;
    display: grid;
    align-content: start;
    gap: 15px;
    padding: 22px;
    border-radius: 20px;
    background: #fff;
}

.task-skeleton span {
    height: 18px;
    border-radius: 8px;
    background: linear-gradient(90deg, #f1e9e4, #faf6f3, #f1e9e4);
    background-size: 200% 100%;
    animation: skeleton 1.2s linear infinite;
}

.task-skeleton span:nth-child(2) {
    width: 60%;
}

.task-skeleton span:nth-child(3) {
    width: 42%;
    margin-top: 80px;
}

.empty-state {
    min-height: 260px;
    display: grid;
    place-items: center;
    align-content: center;
    gap: 10px;
    padding: 30px;
    border: 1px dashed #dbc8bf;
    border-radius: 22px;
    color: #75554d;
    text-align: center;
    background: rgba(255, 255, 255, 0.6);
}

.empty-state strong {
    color: #401c19;
    font-size: 20px;
}

.empty-state p {
    margin: 0;
}

.page-error {
    padding: 12px 15px;
    border-radius: 12px;
    color: #9e1717;
    background: #fff0ef;
}

.form-drop-enter-active,
.form-drop-leave-active {
    transition: 180ms ease;
}

.form-drop-enter-from,
.form-drop-leave-to {
    opacity: 0;
    transform: translateY(-8px);
}

@keyframes skeleton {
    to {
        background-position: -200% 0;
    }
}

@media (max-width: 1180px) {
    .task-grid {
        grid-template-columns: repeat(2, minmax(0, 1fr));
    }
}

@media (max-width: 760px) {
    .task-toolbar,
    .toolbar-actions {
        display: grid;
    }

    .stats {
        grid-template-columns: repeat(3, minmax(0, 1fr));
    }

    .stats article {
        padding: 13px;
    }

    .create-task,
    .task-grid {
        grid-template-columns: 1fr;
    }

    .toolbar-actions {
        grid-template-columns: 1fr 1fr;
    }
}
</style>
