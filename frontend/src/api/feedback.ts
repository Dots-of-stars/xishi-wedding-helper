import { request } from './client';
import type { UserFeedbackRecord } from '../types/api';

export interface SubmitFeedbackPayload {
    page: string;
    rating: number;
    message: string;
}

export function submitFeedback(
    payload: SubmitFeedbackPayload
): Promise<UserFeedbackRecord> {
    return request('/api/feedback', {
        method: 'POST',
        body: payload
    });
}

export function getRecentFeedback(limit = 50): Promise<UserFeedbackRecord[]> {
    return request(`/api/feedback?limit=${limit}`);
}
