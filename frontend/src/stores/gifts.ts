import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import { createGift, getGiftLedger } from '../api/gifts';
import type { CreateGiftPayload } from '../api/gifts';
import type { GiftRecord } from '../types/api';

export const useGiftStore = defineStore('gifts', () => {
    const records = ref<GiftRecord[]>([]);
    const total = ref(0);
    const count = ref(0);
    const loading = ref(false);
    const submitting = ref(false);
    const error = ref('');

    const formattedTotal = computed(() => (
        new Intl.NumberFormat('zh-CN', {
            style: 'currency',
            currency: 'CNY'
        }).format(total.value)
    ));

    async function load(): Promise<void> {
        loading.value = true;
        error.value = '';
        try {
            const ledger = await getGiftLedger();
            records.value = ledger.records;
            total.value = Number(ledger.total);
            count.value = ledger.count;
        } catch (loadError) {
            error.value = loadError instanceof Error ? loadError.message : '礼金记录加载失败';
        } finally {
            loading.value = false;
        }
    }

    async function add(payload: CreateGiftPayload): Promise<GiftRecord> {
        submitting.value = true;
        error.value = '';
        try {
            const record = await createGift(payload);
            records.value = [record, ...records.value];
            total.value += Number(record.amount);
            count.value += 1;
            return record;
        } catch (submitError) {
            error.value = submitError instanceof Error ? submitError.message : '礼金保存失败';
            throw submitError;
        } finally {
            submitting.value = false;
        }
    }

    function reset(): void {
        records.value = [];
        total.value = 0;
        count.value = 0;
        loading.value = false;
        submitting.value = false;
        error.value = '';
    }

    return {
        records,
        total,
        count,
        loading,
        submitting,
        error,
        formattedTotal,
        load,
        add,
        reset
    };
});
