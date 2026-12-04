<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { RouterLink } from 'vue-router';
import { storeToRefs } from 'pinia';
import { useAuthStore } from '../../stores/auth';
import { useTaskStore } from '../../stores/tasks';
import { formatDateTime } from '../../utils/format';
import { getCoupleInfo } from '../../api/auth';

const emit = defineEmits<{
    openAssistant: [];
}>();

const auth = useAuthStore();
const taskStore = useTaskStore();
const coupleLabel = ref('新郎 & 新娘');
const {
    tasks,
    loading,
    stats
} = storeToRefs(taskStore);

const weddingDate = new Date(
    import.meta.env.VITE_WEDDING_DATE || '2027-04-18T00:00:00+08:00'
);

const greeting = computed(() => {
    const hour = new Date().getHours();
    if (hour < 6) {
        return '夜深了';
    }
    if (hour < 11) {
        return '早安';
    }
    if (hour < 14) {
        return '中午好';
    }
    if (hour < 18) {
        return '下午好';
    }
    return '晚上好';
});

const daysRemaining = computed(() => {
    const milliseconds = weddingDate.getTime() - Date.now();
    return Math.max(0, Math.ceil(milliseconds / 86_400_000));
});

const weddingDateLabel = computed(() => (
    new Intl.DateTimeFormat('zh-CN', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        weekday: 'short'
    }).format(weddingDate)
));

const progress = computed(() => (
    stats.value.total === 0
        ? 0
        : Math.round((stats.value.done / stats.value.total) * 100)
));

const todayTasks = computed(() => (
    tasks.value
        .filter((task) => (task.status || 'TODO').toUpperCase() !== 'DONE')
        .slice()
        .sort((left, right) => {
            if (!left.dueTime && !right.dueTime) {
                return right.id - left.id;
            }
            if (!left.dueTime) {
                return 1;
            }
            if (!right.dueTime) {
                return -1;
            }
            return new Date(left.dueTime).getTime() - new Date(right.dueTime).getTime();
        })
        .slice(0, 4)
));

function taskMeta(task: (typeof tasks.value)[number]): string {
    if (task.dueTime) {
        return `截止 ${formatDateTime(task.dueTime)}`;
    }
    return task.ownerName ? `负责人 · ${task.ownerName}` : '筹备任务';
}

onMounted(async () => {
    void taskStore.load();
    try {
        const couple = await getCoupleInfo();
        coupleLabel.value = [
            couple.groomName || '新郎',
            couple.brideName || '新娘'
        ].join(' & ');
    } catch {
        // 使用默认新人文案。
    }
});
</script>

<template>
    <div class="home-dashboard">
        <header class="home-greeting">
            <div>
                <p>{{ greeting }}，{{ auth.displayName }}</p>
                <span>愿所有期盼，如期而至</span>
            </div>
            <span
                class="home-avatar"
                role="img"
                :aria-label="`当前身份：${auth.displayName}`">
                {{ auth.displayName.slice(0, 1) }}
            </span>
        </header>

        <section class="wedding-hero" aria-label="婚礼倒计时">
            <div class="wedding-hero-copy">
                <span>距离婚礼还有</span>
                <strong>{{ daysRemaining }}<small>天</small></strong>
                <p>{{ weddingDateLabel }}</p>
                <span class="hero-couple">{{ coupleLabel }}</span>
            </div>
            <div class="wedding-hero-art" aria-hidden="true">
                <span class="hero-orbit"></span>
                <svg viewBox="0 0 180 120">
                    <circle cx="69" cy="60" r="36" fill="none" />
                    <circle cx="111" cy="60" r="36" fill="none" />
                    <path d="M100 29 111 17l11 12-11 11z" />
                    <path d="m82 22 8-13 8 13" />
                </svg>
            </div>
            <div class="wedding-progress">
                <span>筹备进度</span>
                <strong>{{ progress }}%</strong>
                <i><b :style="{ width: `${progress}%` }"></b></i>
            </div>
        </section>

        <button class="assistant-invite" type="button" @click="emit('openAssistant')">
            <span class="assistant-invite-mark" aria-hidden="true">
                <svg viewBox="0 0 28 28">
                    <path d="M14 3c1.1 5.2 3.8 7.9 9 9-5.2 1.1-7.9 3.8-9 9-1.1-5.2-3.8-7.9-9-9 5.2-1.1 7.9-3.8 9-9Z" />
                </svg>
            </span>
            <span>
                <strong>问问喜喜</strong>
                <small>婚礼筹备、任务推进，都可以交给我</small>
            </span>
            <span class="assistant-invite-arrow" aria-hidden="true">›</span>
        </button>

        <section class="today-section">
            <header>
                <div>
                    <span>TODAY</span>
                    <h2>今日待办</h2>
                </div>
                <RouterLink to="/dashboard/tasks">查看全部</RouterLink>
            </header>

            <div v-if="loading" class="today-loading" aria-label="正在加载任务">
                <span v-for="index in 3" :key="index"></span>
            </div>

            <div v-else-if="todayTasks.length === 0" class="today-empty">
                <span>今日暂无待办</span>
                <RouterLink to="/dashboard/tasks">去安排一件事</RouterLink>
            </div>

            <div v-else class="today-list">
                <RouterLink
                    v-for="task in todayTasks"
                    :key="task.id"
                    class="today-task"
                    to="/dashboard/tasks">
                    <span
                        class="today-check"
                        :class="`is-${(task.status || 'TODO').toLowerCase()}`"
                        aria-hidden="true">
                        {{ (task.status || 'TODO').toUpperCase() === 'DOING' ? '·' : '' }}
                    </span>
                    <span class="today-task-copy">
                        <strong>{{ task.title }}</strong>
                        <small>{{ taskMeta(task) }}</small>
                    </span>
                    <span class="today-status">
                        {{ (task.status || 'TODO').toUpperCase() === 'DOING' ? '进行中' : '待办' }}
                    </span>
                </RouterLink>
            </div>
        </section>

        <RouterLink class="all-tasks-card" to="/dashboard/tasks">
            <span>
                <small>全部筹备事项</small>
                <strong>{{ stats.total }} 项</strong>
            </span>
            <span>
                <small>已完成</small>
                <strong>{{ stats.done }} 项</strong>
            </span>
            <b>›</b>
        </RouterLink>
    </div>
</template>

<style scoped>
.home-dashboard {
    display: grid;
    gap: 18px;
    max-width: 1080px;
    margin: 0 auto;
    padding-bottom: 92px;
}

.home-greeting {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 18px;
}

.home-greeting p {
    margin: 0 0 5px;
    color: var(--app-text);
    font-size: clamp(1.35rem, 5vw, 2rem);
    font-weight: 800;
}

.home-greeting span {
    color: var(--app-muted);
    font-size: 13px;
}

.home-avatar {
    width: 48px;
    height: 48px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border: 1px solid var(--app-line-strong);
    border-radius: 50%;
    color: var(--app-primary-ink);
    background: var(--app-primary-soft);
    font-family: var(--app-display-font);
    font-size: 24px;
    box-shadow: 0 10px 24px var(--app-shadow);
}

.wedding-hero {
    position: relative;
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    gap: 20px;
    min-height: 210px;
    overflow: hidden;
    padding: 24px;
    border: 1px solid var(--app-hero-line);
    border-radius: 28px;
    color: var(--app-hero-text);
    background: var(--app-hero-bg);
    box-shadow: 0 24px 52px var(--app-shadow-strong);
}

.wedding-hero::before,
.wedding-hero::after {
    position: absolute;
    border: 1px solid var(--app-hero-line);
    border-radius: 50%;
    content: "";
    pointer-events: none;
}

.wedding-hero::before {
    top: -70px;
    right: -40px;
    width: 230px;
    height: 230px;
}

.wedding-hero::after {
    right: 72px;
    bottom: -95px;
    width: 180px;
    height: 180px;
}

.wedding-hero-copy {
    position: relative;
    z-index: 1;
}

.wedding-hero-copy > span {
    color: var(--app-hero-muted);
    font-size: 13px;
}

.wedding-hero-copy strong {
    display: block;
    margin: 4px 0;
    font-size: clamp(3.2rem, 12vw, 5.4rem);
    line-height: 0.95;
    letter-spacing: -0.04em;
}

.wedding-hero-copy strong small {
    margin-left: 6px;
    font-size: 17px;
    letter-spacing: 0;
}

.wedding-hero-copy p {
    margin: 9px 0 0;
    color: var(--app-hero-muted);
    font-size: 13px;
}

.hero-couple {
    display: inline-block;
    margin-top: 8px;
    padding: 4px 9px;
    border: 1px solid var(--app-hero-line);
    border-radius: 999px;
    color: var(--app-hero-muted);
    font-size: 12px;
}

.wedding-hero-art {
    position: relative;
    z-index: 1;
    align-self: center;
    width: clamp(130px, 36vw, 190px);
    opacity: 0.92;
}

.wedding-hero-art svg {
    position: relative;
    z-index: 1;
    display: block;
    width: 100%;
    overflow: visible;
    fill: none;
    stroke: currentColor;
    stroke-width: 2.4;
}

.hero-orbit {
    position: absolute;
    inset: 15% 4% auto;
    height: 70%;
    border: 1px solid var(--app-hero-line);
    border-radius: 50%;
    filter: blur(1px);
}

.wedding-progress {
    position: relative;
    z-index: 1;
    grid-column: 1 / -1;
    display: grid;
    grid-template-columns: auto auto;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding-top: 13px;
    border-top: 1px solid var(--app-hero-line);
    color: var(--app-hero-muted);
    font-size: 12px;
}

.wedding-progress strong {
    color: var(--app-hero-text);
}

.wedding-progress i {
    grid-column: 1 / -1;
    height: 5px;
    overflow: hidden;
    border-radius: 999px;
    background: var(--app-hero-track);
}

.wedding-progress b {
    display: block;
    height: 100%;
    border-radius: inherit;
    background: var(--app-hero-progress);
    transition: width 500ms ease;
}

.assistant-invite {
    display: flex;
    align-items: center;
    gap: 13px;
    width: 100%;
    padding: 15px 17px;
    border: 1px solid var(--app-line);
    border-radius: 20px;
    color: var(--app-text);
    text-align: left;
    background: var(--app-surface);
    box-shadow: 0 12px 28px var(--app-shadow);
    cursor: pointer;
}

.assistant-invite-mark {
    width: 46px;
    height: 46px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 15px;
    color: var(--app-primary);
    background: var(--app-primary-soft);
}

.assistant-invite-mark svg {
    width: 26px;
    fill: currentColor;
}

.assistant-invite > span:nth-child(2) {
    min-width: 0;
    flex: 1;
}

.assistant-invite strong,
.assistant-invite small {
    display: block;
}

.assistant-invite strong {
    font-size: 15px;
}

.assistant-invite small {
    margin-top: 3px;
    color: var(--app-muted);
    font-size: 12px;
}

.assistant-invite-arrow {
    color: var(--app-muted);
    font-size: 24px;
}

.today-section {
    display: grid;
    gap: 10px;
}

.today-section > header {
    display: flex;
    align-items: flex-end;
    justify-content: space-between;
    gap: 16px;
    padding: 5px 3px 0;
}

.today-section header span {
    color: var(--app-primary);
    font-size: 12px;
    font-weight: 800;
    letter-spacing: 0.18em;
}

.today-section h2 {
    margin: 3px 0 0;
    color: var(--app-text);
    font-family: var(--app-display-font);
    font-size: 22px;
    font-weight: 500;
}

.today-section header a {
    display: inline-flex;
    min-height: 44px;
    align-items: center;
    color: var(--app-muted);
    font-size: 12px;
    text-decoration: none;
}

.today-list {
    overflow: hidden;
    border: 1px solid var(--app-line);
    border-radius: 22px;
    background: var(--app-surface);
    box-shadow: 0 12px 30px var(--app-shadow);
}

.today-task {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 14px 16px;
    color: var(--app-text);
    text-decoration: none;
}

.today-task + .today-task {
    border-top: 1px solid var(--app-line);
}

.today-check {
    width: 20px;
    height: 20px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border: 1.5px solid var(--app-line-strong);
    border-radius: 50%;
    color: var(--app-surface);
    font-size: 22px;
    line-height: 1;
}

.today-check.is-doing {
    border-color: var(--app-primary);
    color: var(--app-primary);
}

.today-task-copy {
    min-width: 0;
    flex: 1;
}

.today-task-copy strong,
.today-task-copy small {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
}

.today-task-copy strong {
    font-size: 13px;
}

.today-task-copy small {
    margin-top: 4px;
    color: var(--app-muted);
    font-size: 12px;
}

.today-status {
    flex: 0 0 auto;
    padding: 4px 9px;
    border-radius: 999px;
    color: var(--app-primary-ink);
    background: var(--app-primary-soft);
    font-size: 12px;
    font-weight: 800;
}

.today-loading {
    display: grid;
    gap: 8px;
}

.today-loading span {
    height: 64px;
    border-radius: 18px;
    background: linear-gradient(90deg, var(--app-surface), var(--app-surface-2), var(--app-surface));
    background-size: 200% 100%;
    animation: home-skeleton 1.2s linear infinite;
}

.today-empty {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    padding: 20px;
    border: 1px dashed var(--app-line-strong);
    border-radius: 20px;
    color: var(--app-muted);
    background: color-mix(in srgb, var(--app-surface) 78%, transparent);
}

.today-empty a {
    display: inline-flex;
    min-height: 44px;
    align-items: center;
    color: var(--app-primary);
    font-size: 12px;
    text-decoration: none;
}

.all-tasks-card {
    display: grid;
    grid-template-columns: 1fr 1fr auto;
    align-items: center;
    gap: 18px;
    padding: 17px 18px;
    border: 1px solid var(--app-line);
    border-radius: 19px;
    color: var(--app-text);
    text-decoration: none;
    background: var(--app-surface);
}

.all-tasks-card small,
.all-tasks-card strong {
    display: block;
}

.all-tasks-card small {
    color: var(--app-muted);
    font-size: 12px;
}

.all-tasks-card strong {
    margin-top: 3px;
    font-size: 16px;
}

.all-tasks-card b {
    color: var(--app-muted);
    font-size: 23px;
}

@keyframes home-skeleton {
    to {
        background-position: -200% 0;
    }
}

@media (max-width: 520px) {
    .home-dashboard {
        gap: 15px;
    }

    .wedding-hero {
        min-height: 220px;
        padding: 20px;
        border-radius: 24px;
    }

    .wedding-hero-art {
        width: 132px;
    }
}

@media (min-width: 900px) {
    .home-dashboard {
        grid-template-columns: minmax(0, 1.55fr) minmax(320px, 0.9fr);
        grid-template-rows: auto minmax(0, 1fr) auto auto;
        align-items: stretch;
        min-height: calc(100dvh - 92px);
        padding-bottom: 0;
    }

    .home-greeting {
        grid-column: 1 / -1;
    }

    .wedding-hero {
        grid-column: 1;
        grid-row: 2 / span 2;
        height: 100%;
        min-height: 420px;
        align-content: space-between;
    }

    .wedding-hero-copy strong {
        font-size: clamp(5rem, 8vw, 7rem);
    }

    .wedding-hero-art {
        width: min(250px, 70%);
    }

    .assistant-invite {
        grid-column: 2;
        grid-row: 2;
        min-height: 120px;
    }

    .today-section {
        grid-column: 2;
        grid-row: 3;
        align-content: start;
        min-height: 280px;
    }

    .all-tasks-card {
        grid-column: 1 / -1;
        grid-row: 4;
    }
}
</style>
