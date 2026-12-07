import { request } from './client';
import type { TaskItem } from '../types/api';

export interface CreateTaskPayload {
    title: string;
    dueTime?: string | null;
}

export function getTasks(): Promise<TaskItem[]> {
    return request('/api/tasks');
}

export function getTaskCount(): Promise<{ count: number }> {
    return request('/api/tasks/count');
}

export function createTask(payload: CreateTaskPayload): Promise<TaskItem> {
    return request('/api/tasks', {
        method: 'POST',
        body: payload
    });
}

export function updateTaskStatus(id: number, status: string): Promise<TaskItem> {
    return request(`/api/tasks/${id}/status`, {
        method: 'PATCH',
        body: { status }
    });
}
