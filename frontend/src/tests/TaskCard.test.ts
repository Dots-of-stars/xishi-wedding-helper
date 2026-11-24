import { createApp, nextTick } from 'vue';
import { describe, expect, it } from 'vitest';
import TaskCard from '../components/tasks/TaskCard.vue';
import type { TaskItem } from '../types/api';

const task: TaskItem = {
    id: 7,
    title: '确认接亲路线',
    ownerName: '新郎',
    status: 'TODO',
    dueTime: '2026-11-25T18:00:00'
};

describe('TaskCard', () => {
    it('renders owner, status and countdown and emits complete', async () => {
        const root = document.createElement('div');
        let completed: TaskItem | null = null;
        const app = createApp(TaskCard, {
            task,
            now: new Date('2026-11-25T12:00:00').getTime(),
            pending: false,
            onComplete: (value: TaskItem) => {
                completed = value;
            }
        });
        app.mount(root);

        expect(root.textContent).toContain('确认接亲路线');
        expect(root.textContent).toContain('负责人 · 新郎');
        expect(root.textContent).toContain('待处理');
        expect(root.textContent).toContain('剩余 06小时00分00秒');

        root.querySelector<HTMLButtonElement>('.task-complete')?.click();
        await nextTick();

        expect(completed).toEqual(task);
        app.unmount();
    });

    it('weakens completed cards and removes the action', () => {
        const root = document.createElement('div');
        const app = createApp(TaskCard, {
            task: { ...task, status: 'DONE' },
            now: Date.now(),
            pending: false
        });
        app.mount(root);

        expect(root.querySelector('.task-card')?.classList.contains('is-completed')).toBe(true);
        expect(root.textContent).toContain('已完成');
        expect(root.querySelector('.task-complete')).toBeNull();
        app.unmount();
    });
});
