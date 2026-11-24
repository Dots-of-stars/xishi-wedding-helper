<script setup lang="ts">
import { computed } from 'vue';
import type { TaskItem } from '../../types/api';
import { formatCountdown, formatDateTime } from '../../utils/format';

const props = defineProps<{
    task: TaskItem;
    now: number;
    pending: boolean;
}>();

const emit = defineEmits<{
    complete: [task: TaskItem];
}>();

const status = computed(() => (props.task.status || 'TODO').toUpperCase());
const isDone = computed(() => status.value === 'DONE');
const statusLabel = computed(() => {
    if (status.value === 'DONE') {
        return '已完成';
    }
    if (status.value === 'DOING') {
        return '处理中';
    }
    return '待处理';
});

const countdown = computed(() => {
    if (!props.task.dueTime) {
        return '';
    }
    const dueAt = new Date(props.task.dueTime).getTime();
    if (Number.isNaN(dueAt)) {
        return '';
    }
    const remaining = dueAt - props.now;
    return remaining <= 0 ? '已超时' : `剩余 ${formatCountdown(remaining)}`;
});
</script>

<template>
    <article
        class="task-card"
        :class="{ 'is-completed': isDone, 'is-pending': pending }">
        <header>
            <h3>{{ task.title || '未命名任务' }}</h3>
            <span class="task-status" :class="`status-${status.toLowerCase()}`">
                {{ statusLabel }}
            </span>
        </header>

        <p class="task-owner">
            <span aria-hidden="true">人</span>
            负责人 · {{ task.ownerName || '未指定' }}
        </p>

        <footer>
            <div>
                <small>截止时间</small>
                <strong>{{ formatDateTime(task.dueTime) }}</strong>
            </div>
            <span
                v-if="countdown"
                class="task-countdown"
                :class="{ 'is-overdue': countdown === '已超时' }">
                {{ countdown }}
            </span>
        </footer>

        <button
            v-if="!isDone"
            class="task-complete"
            type="button"
            :disabled="pending"
            @click="emit('complete', task)">
            {{ pending ? '正在完成...' : '标记完成' }}
        </button>
    </article>
</template>

<style scoped>
.task-card {
    position: relative;
    display: flex;
    flex-direction: column;
    gap: 18px;
    min-height: 230px;
    padding: 22px;
    border: 1px solid rgba(142, 51, 38, 0.1);
    border-radius: 20px;
    background: #fff;
    box-shadow: 0 13px 34px rgba(83, 38, 24, 0.08);
    transition:
        transform 180ms ease,
        box-shadow 180ms ease,
        opacity 180ms ease;
}

.task-card:hover {
    transform: translateY(-4px);
    box-shadow: 0 20px 42px rgba(83, 38, 24, 0.14);
}

.task-card.is-completed {
    opacity: 0.6;
}

.task-card.is-completed h3 {
    text-decoration: line-through;
}

.task-card.is-pending {
    pointer-events: none;
}

header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
}

h3 {
    margin: 0;
    color: #401c19;
    font-size: 20px;
    line-height: 1.45;
}

.task-status {
    flex: 0 0 auto;
    padding: 6px 10px;
    border-radius: 999px;
    color: #fff;
    font-size: 12px;
    font-weight: 700;
}

.status-todo {
    background: #d32f2f;
}

.status-doing {
    background: #b77a16;
}

.status-done {
    background: #2e7d32;
}

.task-owner {
    margin: 0;
    color: #82675f;
    font-size: 13px;
}

.task-owner span {
    display: inline-grid;
    width: 22px;
    height: 22px;
    margin-right: 6px;
    place-items: center;
    border-radius: 8px;
    color: #a16135;
    background: #fbefe7;
    font-family: "KaiTi", serif;
}

footer {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 12px;
    margin-top: auto;
}

footer small,
footer strong {
    display: block;
}

footer small {
    color: #a48981;
    font-size: 11px;
}

footer strong {
    margin-top: 4px;
    color: #61443d;
    font-size: 13px;
}

.task-countdown {
    color: #b71c1c;
    font-size: 13px;
    font-weight: 700;
    text-align: right;
}

.task-countdown.is-overdue {
    animation: overdue-pulse 1.4s ease-in-out infinite;
}

.task-complete {
    min-height: 42px;
    border: 0;
    border-radius: 13px;
    color: #fff7dd;
    background: linear-gradient(135deg, #c62828, #8e0000);
    font-weight: 700;
    cursor: pointer;
}

.task-complete:disabled {
    opacity: 0.6;
    cursor: wait;
}

@keyframes overdue-pulse {
    50% {
        opacity: 0.55;
    }
}
</style>
