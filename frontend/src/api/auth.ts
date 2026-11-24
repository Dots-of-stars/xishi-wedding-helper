import { request } from './client';
import type {
    CoupleInfo,
    LoginProfile,
    SendSmsResponse,
    SessionProfile
} from '../types/api';

export interface LoginPayload {
    username: string;
    password: string;
}

export interface RegisterPayload {
    username: string;
    displayName: string;
    role: string;
    customRole?: string | null;
    phone: string;
    smsCode: string;
    password: string;
}

export interface SmsLoginPayload {
    phone: string;
    code: string;
}

export function login(payload: LoginPayload): Promise<LoginProfile> {
    return request('/api/auth/login', {
        method: 'POST',
        auth: false,
        body: payload
    });
}

export function register(payload: RegisterPayload): Promise<LoginProfile> {
    return request('/api/auth/register', {
        method: 'POST',
        auth: false,
        body: payload
    });
}

export function smsLogin(payload: SmsLoginPayload): Promise<LoginProfile> {
    return request('/api/auth/sms-login', {
        method: 'POST',
        auth: false,
        body: payload
    });
}

export function refreshSession(): Promise<LoginProfile> {
    return request('/api/auth/refresh', {
        method: 'POST',
        auth: false
    });
}

export function getSession(): Promise<SessionProfile> {
    return request('/api/auth/session', {
        method: 'GET',
        retryOnUnauthorized: false
    });
}

export function sendSmsCode(
    phone: string,
    purpose: 'REGISTER' | 'LOGIN' | 'BIND'
): Promise<SendSmsResponse> {
    return request('/api/auth/sms/send-code', {
        method: 'POST',
        auth: false,
        body: { phone, purpose }
    });
}

export function logoutRequest(): Promise<void> {
    return request('/api/auth/logout', {
        method: 'POST',
        auth: false
    });
}

export function getCoupleInfo(): Promise<CoupleInfo> {
    return request('/api/public/couple', {
        method: 'GET',
        auth: false
    });
}
