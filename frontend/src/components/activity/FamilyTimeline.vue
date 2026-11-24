<script setup lang="ts">
import { onMounted } from 'vue';
import { storeToRefs } from 'pinia';
import { useActivityStore } from '../../stores/activity';
import { formatDateTime } from '../../utils/format';

const activityStore = useActivityStore();
const { records, loading, error } = storeToRefs(activityStore);

function actionMark(action: string): string {
    if (action === 'GIFT_RECORDED') {
        return '礼';
    }
    if (action === 'TASK_COMPLETED') {
        return '成';
    }
    if (action === 'TASK_CREATED') {
        return '新';
    }
    if (action === 'TASK_DELETED') {
        return '删';
    }
    return '动';
}

onMounted(activityStore.load);
</script>

<template>
    <div class="activity-page">
        <header class="activity-header">
            <div>
                <span>FAMILY MOMENTS</span>
                <h2>家庭动态</h2>
                <p>任务推进与礼金登记会自动汇总，礼金金额始终脱敏。</p>
            </div>
            <button type="button" @click="activityStore.load">刷新动态</button>
        </header>

        <div v-if="loading" class="activity-list">
            <article v-for="index in 6" :key="index" class="activity-skeleton"></article>
        </div>
        <div v-else-if="error" class="activity-empty">
            <strong>动态加载失败</strong>
            <p>{{ error }}</p>
        </div>
        <div v-else-if="records.length === 0" class="activity-empty">
            <strong>还没有家庭动态</strong>
            <p>创建任务或登记礼金后，这里会留下协作记录。</p>
        </div>
        <ol v-else class="activity-list">
            <li v-for="record in records" :key="record.id">
                <span class="activity-mark" aria-hidden="true">{{ actionMark(record.action) }}</span>
                <div>
                    <p><strong>{{ record.actorName }}</strong> {{ record.summary }}</p>
                    <small>{{ formatDateTime(record.createdAt) }}</small>
                </div>
            </li>
        </ol>
    </div>
</template>

<style scoped>
.activity-page {
    display: grid;
    gap: 22px;
}

.activity-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 20px;
}

.activity-header > div > span {
    color: #a5683f;
    font-size: 10px;
    letter-spacing: 0.18em;
}

.activity-header h2 {
    margin: 6px 0;
    color: #401c19;
    font-family: "KaiTi", serif;
    font-size: clamp(1.9rem, 4vw, 2.7rem);
    font-weight: 500;
}

.activity-header p {
    margin: 0;
    color: #82675f;
}

.activity-header button {
    min-height: 44px;
    padding: 0 16px;
    border: 1px solid rgba(142, 0, 0, 0.16);
    border-radius: 13px;
    color: #8e0000;
    background: #fff;
    font-weight: 700;
    cursor: pointer;
}

.activity-list {
    display: grid;
    gap: 12px;
    margin: 0;
    padding: 0;
    list-style: none;
}

.activity-list li {
    display: flex;
    align-items: center;
    gap: 15px;
    padding: 17px 19px;
    border: 1px solid rgba(139, 92, 52, 0.1);
    border-radius: 18px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 10px 28px rgba(83, 38, 24, 0.06);
}

.activity-mark {
    width: 42px;
    height: 42px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 14px;
    color: #7d0911;
    background: linear-gradient(145deg, #ffe9a9, #d7a43e);
    font-family: "KaiTi", serif;
    font-size: 21px;
}

.activity-list p {
    margin: 0;
    color: #51352f;
    line-height: 1.6;
}

.activity-list small {
    color: #9b7d74;
}

.activity-skeleton {
    min-height: 76px;
    border-radius: 18px;
    background: linear-gradient(90deg, #f1e9e4, #faf6f3, #f1e9e4);
    background-size: 200% 100%;
    animation: skeleton 1.2s linear infinite;
}

.activity-empty {
    min-height: 260px;
    display: grid;
    place-items: center;
    align-content: center;
    gap: 8px;
    border: 1px dashed #dbc8bf;
    border-radius: 22px;
    color: #82675f;
    text-align: center;
}

.activity-empty p {
    margin: 0;
}

@keyframes skeleton {
    to {
        background-position: -200% 0;
    }
}

@media (max-width: 640px) {
    .activity-header {
        display: grid;
    }
}
</style>
