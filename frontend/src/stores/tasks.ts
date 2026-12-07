import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import {
    createTask,
    getTaskCount,
    getTasks,
    updateTaskStatus
} from '../api/tasks';
import type { CreateTaskPayload } from '../api/tasks';
import type { TaskItem } from '../types/api';

export type TaskFilter = 'ALL' | 'TODO' | 'DOING' | 'DONE';

function normalizeStatus(status: string | null | undefined): string {
    return (status || 'TODO').toUpperCase();
}

export const useTaskStore = defineStore('tasks', () => {
    const tasks = ref<TaskItem[]>([]);
    const serverCount = ref(0);
    const filter = ref<TaskFilter>('ALL');
    const loading = ref(false);
    const error = ref('');
    const pendingIds = ref<Set<number>>(new Set());
    let requestSequence = 0;

    const stats = computed(() => {
        const done = tasks.value.filter((task) => normalizeStatus(task.status) === 'DONE').length;
        const doing = tasks.value.filter((task) => normalizeStatus(task.status) === 'DOING').length;
        return {
            total: Math.max(serverCount.value, tasks.value.length),
            pending: Math.max(serverCount.value, tasks.value.length) - done - doing,
            doing,
            done
        };
    });

    const filteredTasks = computed(() => {
        const filtered = tasks.value.filter((task) => {
            const status = normalizeStatus(task.status);
            if (filter.value === 'DONE') {
                return status === 'DONE';
            }
            if (filter.value === 'DOING') {
                return status === 'DOING';
            }
            if (filter.value === 'TODO') {
                return status === 'TODO';
            }
            return true;
        });
        return [...filtered].sort((left, right) => right.id - left.id);
    });

    const urgentTask = computed(() => {
        const deadline = Date.now() + 24 * 60 * 60 * 1000;
        return tasks.value
            .filter((task) => {
                if (normalizeStatus(task.status) === 'DONE' || !task.dueTime) {
                    return false;
                }
                const dueAt = new Date(task.dueTime).getTime();
                return !Number.isNaN(dueAt) && dueAt < deadline;
            })
            .sort((left, right) => (
                new Date(left.dueTime as string).getTime()
                - new Date(right.dueTime as string).getTime()
            ))[0] || null;
    });

    async function load(): Promise<void> {
        const sequence = ++requestSequence;
        loading.value = true;
        error.value = '';
        try {
            const result = await getTasks();
            if (sequence === requestSequence) {
                tasks.value = result;
            }
            try {
                const count = await getTaskCount();
                if (sequence === requestSequence) {
                    serverCount.value = count.count;
                }
            } catch {
                if (sequence === requestSequence) {
                    serverCount.value = result.length;
                }
            }
        } catch (loadError) {
            if (sequence === requestSequence) {
                error.value = loadError instanceof Error
                    ? loadError.message
                    : '任务加载失败';
            }
        } finally {
            if (sequence === requestSequence) {
                loading.value = false;
            }
        }
    }

    async function add(payload: CreateTaskPayload): Promise<void> {
        const task = await createTask(payload);
        tasks.value = [task, ...tasks.value];
        serverCount.value += 1;
    }

    async function complete(task: TaskItem): Promise<void> {
        if (pendingIds.value.has(task.id) || normalizeStatus(task.status) === 'DONE') {
            return;
        }
        const index = tasks.value.findIndex((candidate) => candidate.id === task.id);
        if (index < 0) {
            return;
        }
        const previous = tasks.value[index];
        tasks.value[index] = {
            ...previous,
            status: 'DONE'
        };
        pendingIds.value = new Set([...pendingIds.value, task.id]);
        try {
            const saved = await updateTaskStatus(task.id, 'DONE');
            tasks.value[index] = saved;
        } catch (completeError) {
            tasks.value[index] = previous;
            throw completeError;
        } finally {
            const nextPending = new Set(pendingIds.value);
            nextPending.delete(task.id);
            pendingIds.value = nextPending;
        }
    }

    function reset(): void {
        requestSequence += 1;
        tasks.value = [];
        serverCount.value = 0;
        filter.value = 'ALL';
        loading.value = false;
        error.value = '';
        pendingIds.value = new Set();
    }

    return {
        tasks,
        serverCount,
        filter,
        loading,
        error,
        pendingIds,
        stats,
        filteredTasks,
        urgentTask,
        load,
        add,
        complete,
        reset
    };
});
