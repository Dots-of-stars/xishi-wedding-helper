export interface ApiEnvelope<T> {
    code: number;
    message: string;
    data: T;
}

export interface LoginProfile {
    token: string;
    username: string;
    role: string;
    displayName: string;
    customRole?: string | null;
    expiresIn: number;
}

export interface SessionProfile {
    memberId: number;
    username: string;
    role: string;
    displayName: string;
    customRole?: string | null;
    accessTokenExpiresAt: string;
}

export type AuthProfile = LoginProfile & Partial<SessionProfile>;

export interface CoupleInfo {
    groomName?: string;
    brideName?: string;
}

export interface SendSmsResponse {
    debugCode?: string;
    retryAfter?: number;
}
