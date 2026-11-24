import { request } from './client';
import type { GiftLedger, GiftRecord } from '../types/api';

export interface CreateGiftPayload {
    guestName: string;
    amount: number;
    relation?: string | null;
}

export function getGiftLedger(): Promise<GiftLedger> {
    return request('/api/gifts');
}

export function createGift(payload: CreateGiftPayload): Promise<GiftRecord> {
    return request('/api/gifts', {
        method: 'POST',
        body: payload
    });
}
