<script setup lang="ts">
import { nextTick, onMounted, reactive, ref } from 'vue';
import { storeToRefs } from 'pinia';
import { useGiftStore } from '../../stores/gifts';
import { formatCurrency, formatDateTime } from '../../utils/format';
import { toCsv } from '../../utils/csv';

const giftStore = useGiftStore();
const {
    records,
    count,
    loading,
    submitting,
    error,
    formattedTotal
} = storeToRefs(giftStore);
const form = reactive({
    guestName: '',
    amount: '',
    relation: ''
});
const formMessage = ref('');
const confirmDialog = ref<HTMLDialogElement | null>(null);

function openConfirm(): void {
    formMessage.value = '';
    if (!form.guestName.trim()) {
        formMessage.value = '请填写宾客姓名';
        return;
    }
    const amount = Number(form.amount);
    if (!Number.isFinite(amount) || amount <= 0) {
        formMessage.value = '请输入正确的礼金金额';
        return;
    }
    if (confirmDialog.value && !confirmDialog.value.open) {
        confirmDialog.value.showModal();
    }
}

function closeConfirm(): void {
    confirmDialog.value?.close();
}

async function confirmGift(): Promise<void> {
    const amount = Number(form.amount);
    formMessage.value = '';
    try {
        await giftStore.add({
            guestName: form.guestName.trim(),
            amount,
            relation: form.relation.trim() || null
        });
        form.guestName = '';
        form.amount = '';
        form.relation = '';
        formMessage.value = '礼金已登记成功';
        closeConfirm();
    } catch (submitError) {
        formMessage.value = submitError instanceof Error
            ? submitError.message
            : '礼金保存失败';
        closeConfirm();
    }
}

function exportCsv(): void {
    if (records.value.length === 0) {
        formMessage.value = '暂无可导出的礼金记录';
        return;
    }
    const csv = toCsv(
        ['宾客姓名', '礼金金额', '关系备注', '登记时间'],
        records.value.map((record) => [
            record.guestName,
            Number(record.amount).toFixed(2),
            record.relation || '',
            formatDateTime(record.createdAt)
        ])
    );
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `礼金账本-${new Date().toISOString().slice(0, 10)}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    formMessage.value = '礼金 CSV 已导出';
}

onMounted(async () => {
    await giftStore.load();
    await nextTick();
});
</script>

<template>
    <div class="gift-ledger">
        <section class="gift-summary">
            <div>
                <span>累计礼金总额</span>
                <strong>{{ formattedTotal }}</strong>
                <p>共登记 {{ count }} 笔心意</p>
            </div>
            <span class="gift-seal" aria-hidden="true">礼</span>
        </section>

        <section class="gift-form-card">
            <header>
                <div>
                    <span>NEW RECORD</span>
                    <h2>登记一笔礼金</h2>
                    <p>提交前会再次确认金额，避免婚礼现场误触。</p>
                </div>
                <button class="ghost" type="button" @click="giftStore.load">刷新账本</button>
            </header>

            <form @submit.prevent="openConfirm">
                <label>
                    <span>宾客姓名</span>
                    <input v-model="form.guestName" type="text" maxlength="100" placeholder="例如：张叔叔">
                </label>
                <label>
                    <span>礼金金额（元）</span>
                    <input v-model="form.amount" type="number" min="0.01" step="0.01" placeholder="例如：800">
                </label>
                <label>
                    <span>关系备注</span>
                    <input v-model="form.relation" type="text" maxlength="100" placeholder="例如：邻居、同事">
                </label>
                <button class="primary" type="submit" :disabled="submitting">
                    {{ submitting ? '保存中...' : '确认记账' }}
                </button>
            </form>
            <p v-if="formMessage" class="form-message" role="status">{{ formMessage }}</p>
        </section>

        <section class="gift-list-card">
            <header>
                <div>
                    <span>GIFT RECORDS</span>
                    <h2>礼金记录</h2>
                </div>
                <button class="ghost" type="button" @click="exportCsv">导出 CSV</button>
            </header>

            <div v-if="loading" class="gift-loading">
                <span v-for="index in 4" :key="index"></span>
            </div>
            <div v-else-if="error" class="gift-empty">
                <strong>账本加载失败</strong>
                <p>{{ error }}</p>
                <button class="ghost" type="button" @click="giftStore.load">重试</button>
            </div>
            <div v-else-if="records.length === 0" class="gift-empty">
                <strong>还没有礼金记录</strong>
                <p>登记第一份心意后，会自动计入总额。</p>
            </div>
            <div v-else class="gift-records">
                <article v-for="record in records" :key="record.id">
                    <span class="record-mark">囍</span>
                    <div>
                        <strong>{{ record.guestName }}</strong>
                        <small>{{ record.relation || '关系未备注' }} · {{ formatDateTime(record.createdAt) }}</small>
                    </div>
                    <strong class="record-amount">{{ formatCurrency(Number(record.amount)) }}</strong>
                </article>
            </div>
        </section>

        <dialog ref="confirmDialog" class="gift-confirm" @cancel.prevent="closeConfirm">
            <form @submit.prevent="confirmGift">
                <span class="confirm-mark">礼</span>
                <h2>请确认礼金信息</h2>
                <p>
                    <strong>{{ form.guestName }}</strong>
                    的礼金
                    <strong>{{ formatCurrency(Number(form.amount || 0)) }}</strong>
                </p>
                <small>确认后将立即写入父母专属账本。</small>
                <div>
                    <button class="ghost" type="button" @click="closeConfirm">再检查一下</button>
                    <button class="primary" type="submit" :disabled="submitting">
                        {{ submitting ? '保存中...' : '确认入账' }}
                    </button>
                </div>
            </form>
        </dialog>
    </div>
</template>

<style scoped>
.gift-ledger {
    display: grid;
    gap: 20px;
}

.gift-summary {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: clamp(24px, 4vw, 38px);
    border-radius: 24px;
    color: #fff8df;
    background:
        radial-gradient(circle at 90% 20%, rgba(255, 224, 130, 0.2), transparent 14rem),
        linear-gradient(135deg, #a7141b, #71060b);
    box-shadow: 0 20px 45px rgba(113, 6, 11, 0.2);
}

.gift-summary span,
.gift-summary strong,
.gift-summary p {
    display: block;
}

.gift-summary > div > span {
    color: rgba(255, 248, 223, 0.68);
}

.gift-summary strong {
    margin: 8px 0;
    color: #ffe08a;
    font-size: clamp(2.2rem, 6vw, 4.3rem);
    letter-spacing: 0.02em;
}

.gift-summary p {
    margin: 0;
    color: rgba(255, 248, 223, 0.72);
}

.gift-seal {
    width: 104px;
    height: 104px;
    display: grid;
    place-items: center;
    border: 1px solid rgba(255, 224, 138, 0.5);
    border-radius: 30px;
    color: #7d0911;
    background: #f2ca6c;
    font-family: "KaiTi", serif;
    font-size: 52px;
    transform: rotate(4deg);
}

.gift-form-card,
.gift-list-card {
    padding: 24px;
    border: 1px solid rgba(139, 92, 52, 0.1);
    border-radius: 22px;
    background: #fff;
    box-shadow: 0 13px 34px rgba(83, 38, 24, 0.07);
}

header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 16px;
    margin-bottom: 20px;
}

header span {
    color: #a5683f;
    font-size: 10px;
    letter-spacing: 0.18em;
}

h2 {
    margin: 5px 0;
    color: #401c19;
    font-family: "KaiTi", serif;
    font-size: 27px;
    font-weight: 500;
}

header p {
    margin: 0;
    color: #82675f;
}

.gift-form-card form {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
    gap: 14px;
    align-items: end;
}

label {
    display: grid;
    gap: 7px;
}

label span {
    color: #75554d;
    font-size: 12px;
}

input {
    min-height: 46px;
    padding: 0 13px;
    border: 1px solid #e4d5ce;
    border-radius: 12px;
    color: #401c19;
    background: #fffdfb;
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
    color: #fff8df;
    background: linear-gradient(135deg, #c62828, #8e0000);
}

.ghost {
    border: 1px solid rgba(142, 0, 0, 0.16);
    color: #8e0000;
    background: #fff;
}

.form-message {
    margin: 14px 0 0;
    color: #2e7d32;
}

.gift-records {
    display: grid;
    gap: 10px;
}

.gift-records article {
    display: flex;
    align-items: center;
    gap: 13px;
    padding: 14px;
    border-radius: 15px;
    background: #fcf8f5;
}

.record-mark {
    width: 40px;
    height: 40px;
    display: grid;
    flex: 0 0 auto;
    place-items: center;
    border-radius: 13px;
    color: #fff;
    background: #c62828;
    font-family: "KaiTi", serif;
    font-size: 20px;
}

.gift-records article > div {
    flex: 1;
}

.gift-records strong,
.gift-records small {
    display: block;
}

.gift-records small {
    margin-top: 4px;
    color: #937770;
}

.record-amount {
    color: #b71c1c;
    font-size: 18px;
}

.gift-loading {
    display: grid;
    gap: 10px;
}

.gift-loading span {
    height: 66px;
    border-radius: 15px;
    background: linear-gradient(90deg, #f1e9e4, #faf6f3, #f1e9e4);
    background-size: 200% 100%;
    animation: skeleton 1.2s linear infinite;
}

.gift-empty {
    min-height: 180px;
    display: grid;
    place-items: center;
    align-content: center;
    gap: 8px;
    color: #82675f;
    text-align: center;
}

.gift-empty p {
    margin: 0;
}

.gift-confirm {
    width: min(92vw, 440px);
    padding: 0;
    border: 0;
    border-radius: 24px;
    background: transparent;
}

.gift-confirm::backdrop {
    background: rgba(52, 12, 12, 0.58);
    backdrop-filter: blur(5px);
}

.gift-confirm form {
    display: grid;
    justify-items: center;
    gap: 12px;
    padding: 32px;
    border-radius: 24px;
    background: #fffaf5;
    text-align: center;
}

.confirm-mark {
    width: 58px;
    height: 58px;
    display: grid;
    place-items: center;
    border-radius: 18px;
    color: #fff;
    background: #c62828;
    font-family: "KaiTi", serif;
    font-size: 30px;
}

.gift-confirm h2 {
    font-size: 30px;
}

.gift-confirm p {
    margin: 0;
    color: #5f3f38;
}

.gift-confirm p strong {
    color: #b71c1c;
}

.gift-confirm small {
    color: #937770;
}

.gift-confirm form > div {
    display: flex;
    gap: 10px;
    margin-top: 10px;
}

@keyframes skeleton {
    to {
        background-position: -200% 0;
    }
}

@media (max-width: 860px) {
    .gift-form-card form {
        grid-template-columns: 1fr;
    }

    .gift-seal {
        width: 76px;
        height: 76px;
        font-size: 38px;
    }
}
</style>
