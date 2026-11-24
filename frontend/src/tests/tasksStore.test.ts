import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import { getTasks, updateTaskStatus } from '../api/tasks';
import { useTaskStore } from '../stores/tasks';
import type { TaskItem } from '../types/api';

vi.mock('../api/tasks', () => ({
    getTasks: vi.fn(),
    createTask: vi.fn(),
    updateTaskStatus: vi.fn()
}));

const todo: TaskItem = {
    id: 1,
    title: '买喜糖',
    ownerName: '新郎',
    status: 'TODO'
};

describe('task store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
        vi.mocked(getTasks).mockResolvedValue([todo]);
        vi.mocked(updateTaskStatus).mockReset();
    });

    it('optimistically completes a task', async () => {
        vi.mocked(updateTaskStatus).mockResolvedValue({
            ...todo,
            status: 'DONE'
        });
        const store = useTaskStore();
        await store.load();

        const completion = store.complete(store.tasks[0]);

        expect(store.tasks[0].status).toBe('DONE');
        await completion;
        expect(store.stats.done).toBe(1);
    });

    it('rolls back when completion fails', async () => {
        vi.mocked(updateTaskStatus).mockRejectedValue(new Error('network'));
        const store = useTaskStore();
        await store.load();

        await expect(store.complete(store.tasks[0])).rejects.toThrow('network');

        expect(store.tasks[0].status).toBe('TODO');
        expect(store.stats.pending).toBe(1);
    });
});
