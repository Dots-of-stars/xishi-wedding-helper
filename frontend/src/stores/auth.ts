import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import {
    getSession,
    login as loginRequest,
    logoutRequest,
    refreshSession,
    register as registerRequest,
    sendSmsCode,
    smsLogin as smsLoginRequest
} from '../api/auth';
import type {
    LoginPayload,
    RegisterPayload,
    SmsLoginPayload
} from '../api/auth';
import type { AuthProfile, LoginProfile, SessionProfile } from '../types/api';
import { resetWorkspaceStores } from './workspace-session';

let refreshInFlight: Promise<boolean> | null = null;

function persistDisplayProfile(profile: AuthProfile | null): void {
    localStorage.removeItem('authToken');
    if (!profile) {
        localStorage.removeItem('role');
        localStorage.removeItem('memberName');
        localStorage.removeItem('customRole');
        return;
    }
    localStorage.setItem('role', profile.role || 'GUEST');
    localStorage.setItem('memberName', profile.displayName || '访客');
    if (profile.customRole) {
        localStorage.setItem('customRole', profile.customRole);
    } else {
        localStorage.removeItem('customRole');
    }
}

export const useAuthStore = defineStore('auth', () => {
    const accessToken = ref<string | null>(null);
    const profile = ref<AuthProfile | null>(null);
    const ready = ref(false);
    const isAuthenticated = computed(() => Boolean(accessToken.value && profile.value));
    const role = computed(() => profile.value?.role || 'GUEST');
    const displayName = computed(() => profile.value?.displayName || '访客');

    function applyLoginProfile(loginProfile: LoginProfile): void {
        accessToken.value = loginProfile.token;
        profile.value = {
            ...profile.value,
            ...loginProfile
        };
        persistDisplayProfile(profile.value);
    }

    function applySessionProfile(session: SessionProfile): void {
        if (!profile.value) {
            return;
        }
        profile.value = {
            ...profile.value,
            ...session
        };
        persistDisplayProfile(profile.value);
    }

    function clear(): void {
        accessToken.value = null;
        profile.value = null;
        persistDisplayProfile(null);
        resetWorkspaceStores();
    }

    async function refresh(): Promise<boolean> {
        if (refreshInFlight) {
            return refreshInFlight;
        }
        refreshInFlight = (async () => {
            try {
                const loginProfile = await refreshSession();
                applyLoginProfile(loginProfile);
                const session = await getSession();
                applySessionProfile(session);
                ready.value = true;
                return true;
            } catch {
                clear();
                ready.value = true;
                return false;
            } finally {
                refreshInFlight = null;
            }
        })();
        return refreshInFlight;
    }

    async function ensureSession(): Promise<boolean> {
        if (isAuthenticated.value) {
            ready.value = true;
            return true;
        }
        return refresh();
    }

    async function login(payload: LoginPayload): Promise<AuthProfile> {
        const loginProfile = await loginRequest(payload);
        resetWorkspaceStores();
        applyLoginProfile(loginProfile);
        const session = await getSession();
        applySessionProfile(session);
        ready.value = true;
        return profile.value as AuthProfile;
    }

    async function register(payload: RegisterPayload): Promise<AuthProfile> {
        const loginProfile = await registerRequest(payload);
        resetWorkspaceStores();
        applyLoginProfile(loginProfile);
        const session = await getSession();
        applySessionProfile(session);
        ready.value = true;
        return profile.value as AuthProfile;
    }

    async function loginWithSms(payload: SmsLoginPayload): Promise<AuthProfile> {
        const loginProfile = await smsLoginRequest(payload);
        resetWorkspaceStores();
        applyLoginProfile(loginProfile);
        const session = await getSession();
        applySessionProfile(session);
        ready.value = true;
        return profile.value as AuthProfile;
    }

    async function logout(): Promise<void> {
        try {
            await logoutRequest();
        } finally {
            clear();
            ready.value = true;
        }
    }

    return {
        accessToken,
        profile,
        ready,
        isAuthenticated,
        role,
        displayName,
        refresh,
        ensureSession,
        login,
        register,
        loginWithSms,
        sendSmsCode,
        logout,
        clear
    };
});
