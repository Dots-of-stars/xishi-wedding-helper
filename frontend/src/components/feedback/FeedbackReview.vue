<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { getRecentFeedback } from '../../api/feedback';
import type { UserFeedbackRecord } from '../../types/api';
import { formatDateTime } from '../../utils/format';

const records = ref<UserFeedbackRecord[]>([]);
const loading = ref(false);
const error = ref('');

async function load(): Promise<void> {
    loading.value = true;
    error.value = '';
    try {
        records.value = await getRecentFeedback();
    } catch (loadError) {
        error.value = loadError instanceof Error ? loadError.message : '反馈加载失败';
    } finally {
        loading.value = false;
    }
}

onMounted(load);
</script>

<template>
    <div class="feedback-review">
        <header>
            <div>
                <span>FEEDBACK LOOP</span>
                <h2>用户反馈</h2>
                <p>按时间倒序查看家庭成员的评分和建议。</p>
            </div>
            <button type="button" @click="load">刷新反馈</button>
        </header>

        <div v-if="loading" class="feedback-loading">
            <article v-for="index in 5" :key="index"></article>
        </div>
        <div v-else-if="error" class="feedback-empty">{{ error }}</div>
        <div v-else-if="records.length === 0" class="feedback-empty">
            还没有用户反馈
        </div>
        <div v-else class="feedback-list">
            <article v-for="record in records" :key="record.id">
                <div class="feedback-score">{{ record.rating }}/5</div>
                <div>
                    <strong>{{ record.actorName }} · {{ record.role }}</strong>
                    <p>{{ record.message }}</p>
                    <small>{{ record.page || '未记录页面' }} · {{ formatDateTime(record.createdAt) }}</small>
                </div>
            </article>
        </div>
    </div>
</template>

<style scoped>
.feedback-review {
    display: grid;
    gap: 20px;
}

header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
}

header span {
    color: #a5683f;
    font-size: 10px;
    letter-spacing: 0.18em;
}

h2 {
    margin: 6px 0;
    color: #401c19;
    font-family: "KaiTi", serif;
    font-size: 34px;
    font-weight: 500;
}

header p {
    margin: 0;
    color: #82675f;
}

header button {
    min-height: 44px;
    padding: 0 16px;
    border: 1px solid rgba(142, 0, 0, 0.16);
    border-radius: 13px;
    color: #8e0000;
    background: #fff;
    font-weight: 700;
    cursor: pointer;
}

.feedback-list {
    display: grid;
    gap: 12px;
}

.feedback-list article {
    display: grid;
    grid-template-columns: 58px 1fr;
    gap: 14px;
    padding: 18px;
    border-radius: 18px;
    background: #fff;
    box-shadow: 0 10px 28px rgba(83, 38, 24, 0.07);
}

.feedback-score {
    height: 44px;
    display: grid;
    place-items: center;
    border-radius: 14px;
    color: #7d0911;
    background: #f3d278;
    font-weight: 800;
}

.feedback-list p {
    margin: 8px 0;
    color: #51352f;
    line-height: 1.7;
}

.feedback-list small {
    color: #9b7d74;
}

.feedback-loading {
    display: grid;
    gap: 10px;
}

.feedback-loading article {
    min-height: 90px;
    border-radius: 18px;
    background: linear-gradient(90deg, #f1e9e4, #faf6f3, #f1e9e4);
    background-size: 200% 100%;
    animation: skeleton 1.2s linear infinite;
}

.feedback-empty {
    min-height: 220px;
    display: grid;
    place-items: center;
    border: 1px dashed #dbc8bf;
    border-radius: 20px;
    color: #82675f;
}

@keyframes skeleton {
    to {
        background-position: -200% 0;
    }
}
</style>
