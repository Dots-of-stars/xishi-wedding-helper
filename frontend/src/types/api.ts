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

export type TaskStatus = 'TODO' | 'DOING' | 'DONE';

export interface TaskItem {
    id: number;
    title: string;
    ownerName: string;
    ownerMemberId?: number | null;
    status: TaskStatus | string;
    createdAt?: string;
    dueTime?: string | null;
}

export interface GiftRecord {
    id: number;
    guestName: string;
    amount: number;
    relation?: string | null;
    createdAt: string;
}

export interface GiftLedger {
    records: GiftRecord[];
    total: number;
    count: number;
}

export interface GameItem {
    id: number;
    name: string;
    tags?: string | null;
    minPeople?: number | null;
    maxPeople?: number | null;
    durationMin?: number | null;
    props?: string | null;
    rules?: string | null;
    isSafe?: boolean | null;
}

export interface FamilyActivityRecord {
    id: number;
    actorName: string;
    action: string;
    summary: string;
    createdAt: string;
}

export interface UserFeedbackRecord {
    id: number;
    actorName: string;
    role: string;
    page?: string | null;
    rating: number;
    message: string;
    createdAt: string;
}

export interface UserFeedbackRecord {
    id: number;
    actorName: string;
    role: string;
    page?: string | null;
    rating: number;
    message: string;
    createdAt: string;
}

export interface FamilyActivityRecord {
    id: number;
    actorName: string;
    action: string;
    summary: string;
    createdAt: string;
}
