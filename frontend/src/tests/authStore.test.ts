import { beforeEach, describe, expect, it, vi } from 'vitest';
import { createPinia, setActivePinia } from 'pinia';
import {
    getSession,
    refreshSession
} from '../api/auth';
import { useAuthStore } from '../stores/auth';
import { useTaskStore } from '../stores/tasks';
import type { LoginProfile, SessionProfile } from '../types/api';

vi.mock('../api/auth', () => ({
    login: vi.fn(),
    register: vi.fn(),
    smsLogin: vi.fn(),
    refreshSession: vi.fn(),
    getSession: vi.fn(),
    sendSmsCode: vi.fn(),
    logoutRequest: vi.fn(),
    getCoupleInfo: vi.fn()
}));

const loginProfile: LoginProfile = {
    token: 'access-token',
    username: 'groom',
    role: 'GROOM',
    displayName: '新郎',
    expiresIn: 900
};

const sessionProfile: SessionProfile = {
    memberId: 1,
    username: 'groom',
    role: 'GROOM',
    displayName: '新郎',
    accessTokenExpiresAt: '2026-11-24T12:15:00Z'
};

describe('auth store', () => {
    beforeEach(() => {
        setActivePinia(createPinia());
        vi.mocked(refreshSession).mockReset();
        vi.mocked(getSession).mockReset();
        vi.mocked(getSession).mockResolvedValue(sessionProfile);
    });

    it('shares one refresh request across concurrent callers', async () => {
        let resolveRefresh!: (profile: LoginProfile) => void;
        vi.mocked(refreshSession).mockReturnValue(new Promise((resolve) => {
            resolveRefresh = resolve;
        }));
        const store = useAuthStore();

        const first = store.refresh();
        const second = store.refresh();
        resolveRefresh(loginProfile);

        await expect(Promise.all([first, second])).resolves.toEqual([true, true]);
        expect(refreshSession).toHaveBeenCalledTimes(1);
        expect(store.profile?.memberId).toBe(1);
        expect(localStorage.getItem('authToken')).toBeNull();
        expect(localStorage.getItem('role')).toBe('GROOM');
    });

    it('clears both memory and display profile', async () => {
        vi.mocked(refreshSession).mockResolvedValue(loginProfile);
        const store = useAuthStore();
        await store.refresh();
        const tasks = useTaskStore();
        tasks.tasks = [{
            id: 1,
            title: '上一账号任务',
            ownerName: '旧用户',
            status: 'TODO'
        }];

        store.clear();

        expect(store.accessToken).toBeNull();
        expect(store.profile).toBeNull();
        expect(tasks.tasks).toEqual([]);
        expect(localStorage.getItem('role')).toBeNull();
    });
});
